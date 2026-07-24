package com.tradeprint.product.service.services.shipping;

import static com.tradeprint.product.service.constant.CommonConstant.DEFAULT;

import com.fasterxml.jackson.databind.JsonNode;
import com.tradeprint.product.service.exceptions.BusinessException;
import com.tradeprint.product.service.exceptions.ErrorCode;
import com.tradeprint.product.service.models.shipping.CostVerboseRequest;
import com.tradeprint.product.service.models.shipping.LineItem;
import com.tradeprint.product.service.models.shipping.LineItemScore;
import com.tradeprint.product.service.models.shipping.PostCodeZoneResponse;
import com.tradeprint.product.service.models.shipping.ShipDateRequest;
import com.tradeprint.product.service.models.shipping.ShipDateResponse;
import com.tradeprint.product.service.models.shipping.ShippingAddress;
import com.tradeprint.product.service.models.shipping.ShippingInfo;
import com.tradeprint.product.service.models.shipping.ShippingOptionsPayload;
import com.tradeprint.product.service.models.shipping.ShippingOptionsRequest;
import com.tradeprint.product.service.models.shipping.ShippingTaxDraftRequest;
import com.tradeprint.product.service.models.shipping.TaxAddress;
import com.tradeprint.product.service.models.shipping.VariableAttribute;
import com.tradeprint.product.service.models.shipping.ZoneScore;
import com.tradeprint.product.service.services.BackboneService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class ShippingOptionsService implements ShippingService {

  private final BackboneService backboneService;

  @Override
  public ShippingOptionsPayload getShippingOptions(ShippingOptionsRequest request, String tenant) {
    log.info("Fetching shipping options for tenant: {}, cartId: {}", tenant, request.getCartId());

    // Shared mutable holder for per-line-item data collected across the calls below,
    // read back in buildScoreRequestPayload and assembleShippingResponse.
    Map<String, LineItemEnrichment> enrichmentByLineItemId = initEnrichmentMap(request);

    Map<String, CostVerboseRequest> costVerboseRequestMap =
        buildCostVerbosePayloads(request, getSkuToAttributeMap());
    callCostVerbose(costVerboseRequestMap, enrichmentByLineItemId, tenant);
    Map<String, String> postalCodeRequestMap = getPostCodes(request);
    callPostCodeZone(postalCodeRequestMap, enrichmentByLineItemId, tenant);
    populateCostVerboseValues(enrichmentByLineItemId);

    final ShippingOptionsPayload scoreRequestPayload =
        buildScoreRequestPayload(enrichmentByLineItemId, request);
    ShippingOptionsPayload shippingPriceResponse =
        callShippingPriceWithEligibility(scoreRequestPayload, tenant);
    if (StringUtils.isNotBlank(shippingPriceResponse.getErrorMsg())) {
      throw new BusinessException(
          ErrorCode.UNPROCESSABLE_ENTITY, shippingPriceResponse.getErrorMsg());
    }

    callShipDate(request, shippingPriceResponse, enrichmentByLineItemId, tenant);
    callShippingTax(request, shippingPriceResponse, enrichmentByLineItemId, tenant);

    return assembleShippingResponse(shippingPriceResponse, enrichmentByLineItemId);
  }

  // Backbone can return a lineItem entry as null (e.g. for a line item it couldn't
  // process, such as an invalid cartId) instead of omitting it, so filter defensively.
  private List<LineItemScore> getLineItemScores(ShippingOptionsPayload shippingResponse) {
    List<LineItemScore> lineItems = shippingResponse.getLineItem();
    if (lineItems == null) {
      return Collections.emptyList();
    }
    return lineItems.stream().filter(Objects::nonNull).collect(Collectors.toList());
  }

  // Seeds one entry per line item so later concurrent phases can look up and mutate
  // an existing entry by lineItemId rather than racing to create one.
  private Map<String, LineItemEnrichment> initEnrichmentMap(ShippingOptionsRequest request) {
    Map<String, LineItemEnrichment> enrichmentByLineItemId = new ConcurrentHashMap<>();
    for (LineItem lineItem : request.getLineItems()) {
      enrichmentByLineItemId.put(lineItem.getLineItemId(), new LineItemEnrichment());
    }
    return enrichmentByLineItemId;
  }

  private ShippingOptionsPayload assembleShippingResponse(
      ShippingOptionsPayload shippingResponse,
      Map<String, LineItemEnrichment> enrichmentByLineItemId) {
    log.debug("Assembling shipping response");
    List<LineItemScore> lineItems = getLineItemScores(shippingResponse);
    for (LineItemScore lineItem : lineItems) {
      String lineItemId = lineItem.getLineItemId();
      List<ZoneScore> zoneScores = lineItem.getZonescore();
      if (zoneScores == null) {
        continue;
      }
      List<ZoneScore> filteredZoneScores =
          zoneScores.stream()
              .filter(zoneScore -> zoneScore.getShippngInfoList() != null)
              .collect(Collectors.toList());
      LineItemEnrichment enrichment = enrichmentByLineItemId.get(lineItemId);
      JsonNode taxData = enrichment != null ? enrichment.getTaxData() : null;
      Map<String, String> shipDates = enrichment != null ? enrichment.getShipDates() : null;
      mergeShippingTax(filteredZoneScores, taxData);
      mergeShipDate(filteredZoneScores, shipDates);
      lineItem.setZonescore(filteredZoneScores);
    }
    return shippingResponse;
  }

  private List<String> getShippingMethodNames(ShippingOptionsPayload shippingResponse) {
    Set<String> shippingMethodNames = new LinkedHashSet<>();
    List<LineItemScore> lineItems = getLineItemScores(shippingResponse);
    for (LineItemScore lineItemScore : lineItems) {
      List<ZoneScore> zoneScores = lineItemScore.getZonescore();
      if (zoneScores == null) {
        continue;
      }
      for (ZoneScore zoneScore : zoneScores) {
        List<ShippingInfo> shippingInfoList = zoneScore.getShippngInfoList();
        if (shippingInfoList == null) {
          continue;
        }
        for (ShippingInfo shippingInfo : shippingInfoList) {
          shippingMethodNames.add(shippingInfo.getShippingMethod());
        }
      }
    }
    return new ArrayList<>(shippingMethodNames);
  }

  // Fires one backbone call per line item concurrently, then blocks until all complete.
  private void callShippingTax(
      ShippingOptionsRequest requestPayload,
      ShippingOptionsPayload shippingResponse,
      Map<String, LineItemEnrichment> enrichmentByLineItemId,
      String tenant) {
    log.debug("Calling shipping tax");
    List<String> shippingMethodNames = getShippingMethodNames(shippingResponse);
    List<CompletableFuture<Void>> futures = new ArrayList<>();
    for (LineItem lineItem : requestPayload.getLineItems()) {
      futures.add(
          CompletableFuture.runAsync(
              () -> {
                String lineItemId = lineItem.getLineItemId();
                String currency = lineItem.getCurrency();
                ShippingAddress shipToAddress = lineItem.getShipToAddress();
                TaxAddress taxAddress =
                    ShippingScoreRequestBuilder.buildTaxAddress(
                        shipToAddress.getPostalCode(), shipToAddress.getCountryCode());

                ShippingTaxDraftRequest taxDraftRequest =
                    ShippingTaxDraftRequest.builder()
                        .currency(currency)
                        .shipToAddress(taxAddress)
                        .shippingMethodNames(shippingMethodNames)
                        .build();

                log.debug("Shipping tax request: {}", taxDraftRequest);

                try {
                  JsonNode response =
                      backboneService.getShippingTaxDraft(lineItemId, taxDraftRequest, tenant);
                  enrichmentByLineItemId.get(lineItemId).setTaxData(response);
                } catch (Exception e) {
                  log.error("Failed to fetch shipping tax draft for lineItemId {}", lineItemId, e);
                }
              }));
    }
    CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
  }

  private void mergeShippingTax(List<ZoneScore> zoneScores, JsonNode taxData) {
    if (zoneScores == null || taxData == null || taxData.isNull()) {
      return;
    }
    Map<String, JsonNode> taxNodesByShippingMethod = new HashMap<>();
    for (JsonNode taxNode : taxData) {
      JsonNode shippingMethodIdNode = taxNode.get("shippingMethodId");
      if (shippingMethodIdNode == null || shippingMethodIdNode.isNull()) {
        continue;
      }
      taxNodesByShippingMethod.put(shippingMethodIdNode.asText().toLowerCase(), taxNode);
    }
    for (ZoneScore zoneScore : zoneScores) {
      List<ShippingInfo> shippingInfoList = zoneScore.getShippngInfoList();
      if (shippingInfoList == null) {
        continue;
      }
      for (ShippingInfo shippingInfo : shippingInfoList) {
        String shippingMethod = shippingInfo.getShippingMethod();
        if (shippingMethod == null) {
          continue;
        }
        JsonNode taxNode = taxNodesByShippingMethod.get(shippingMethod.toLowerCase());
        if (taxNode == null) {
          continue;
        }
        JsonNode taxRateNode = taxNode.get("taxRate");
        Double shippingPrice = shippingInfo.getShippingPrice();
        if (taxRateNode == null || taxRateNode.isNull() || shippingPrice == null) {
          continue;
        }
        BigDecimal roundedTaxRate =
            BigDecimal.valueOf(taxRateNode.asDouble()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal taxAmount =
            roundedTaxRate
                .multiply(BigDecimal.valueOf(shippingPrice))
                .setScale(0, RoundingMode.HALF_UP);
        shippingInfo.setTaxRate(taxRateNode.asDouble());
        shippingInfo.setTaxAmount(taxAmount.intValue());
      }
    }
  }

  private void mergeShipDate(List<ZoneScore> zoneScores, Map<String, String> shipDateData) {
    if (zoneScores == null || shipDateData == null) {
      return;
    }
    for (ZoneScore zoneScore : zoneScores) {
      List<ShippingInfo> shippingInfoList = zoneScore.getShippngInfoList();
      if (shippingInfoList == null) {
        continue;
      }
      for (ShippingInfo shippingInfo : shippingInfoList) {
        String shippingMethod = shippingInfo.getShippingMethod();
        String shipDate = shipDateData.get(shippingMethod);
        if (StringUtils.isNotEmpty(shipDate)) {
          shippingInfo.setPromiseArrivalDate(shipDate);
        }
      }
    }
  }

  private ShipDateRequest buildShipDateRequest(
      LineItem lineItemFromRequest,
      Map<String, String> variableAttributes,
      LineItemScore lineItemScore) {
    ShippingAddress address = null;
    List<ZoneScore> zoneScores = lineItemScore.getZonescore();
    if (zoneScores != null && !zoneScores.isEmpty()) {
      address = zoneScores.get(0).getAddress();
    }

    return ShipDateRequest.builder()
        .productKey(lineItemFromRequest.getProductKey())
        .quantity(lineItemFromRequest.getQuantity())
        .variableAttributes(variableAttributes)
        .bufferArtworkServiceHours(lineItemFromRequest.getBufferArtworkServiceHours())
        .bufferProductionHours(lineItemFromRequest.getBufferProductionHours())
        .productionTime(lineItemFromRequest.getProductionTime())
        .merchantId(lineItemFromRequest.getMerchantId())
        .fulfillmentLocationId(lineItemFromRequest.getFulfillmentLocationId())
        .productTypeId(lineItemFromRequest.getProductTypeId())
        .deliveryDateFromPricing(lineItemFromRequest.getPromisedArrivalDate())
        .address(address)
        .requestDateTime(Instant.now().toString())
        .build();
  }

  // Fires one backbone call per shipping method per line item concurrently (the heaviest
  // fan-out in this class), then blocks until all complete.
  private void callShipDate(
      ShippingOptionsRequest requestPayload,
      ShippingOptionsPayload shippingResponseData,
      Map<String, LineItemEnrichment> enrichmentByLineItemId,
      String tenant) {
    log.debug("Calling ship date recalculation");
    List<LineItemScore> lineItems = getLineItemScores(shippingResponseData);
    if (lineItems.isEmpty()) {
      return;
    }
    Map<String, LineItem> lineItemsById =
        requestPayload.getLineItems().stream()
            .collect(Collectors.toMap(LineItem::getLineItemId, Function.identity()));
    List<CompletableFuture<Void>> futures = new ArrayList<>();
    for (LineItemScore lineItemScore : lineItems) {
      String lineItemId = lineItemScore.getLineItemId();
      List<ZoneScore> zoneScores = lineItemScore.getZonescore();
      if (zoneScores == null || zoneScores.isEmpty()) {
        continue;
      }
      List<ShippingInfo> shippingInfoList = zoneScores.get(0).getShippngInfoList();
      if (shippingInfoList == null || shippingInfoList.isEmpty()) {
        continue;
      }
      LineItem lineItemFromRequest = lineItemsById.get(lineItemId);
      Map<String, String> variableAttributes =
          ShippingScoreRequestBuilder.transformVariableAttributesToMap(
              lineItemFromRequest.getVariableAttributes());
      Map<String, String> shipDateByMethod = enrichmentByLineItemId.get(lineItemId).getShipDates();
      for (ShippingInfo shippingInfo : shippingInfoList) {
        futures.add(
            CompletableFuture.runAsync(
                () -> {
                  ShipDateRequest shipDateRequest =
                      buildShipDateRequest(lineItemFromRequest, variableAttributes, lineItemScore);
                  String shippingMethod = shippingInfo.getShippingMethod();
                  List<String> carrierServiceKeys = shippingInfo.getCarrierServiceKeys();
                  if (carrierServiceKeys == null || carrierServiceKeys.isEmpty()) {
                    shipDateByMethod.put(
                        shippingMethod, shipDateRequest.getDeliveryDateFromPricing());
                  } else {
                    shipDateRequest.setCarrierServiceKeys(carrierServiceKeys);
                    log.debug("Recalculate arrival date request: {}", shipDateRequest);
                    ShipDateResponse response =
                        backboneService.recalculateArrivalDate(
                            lineItemId, shippingMethod, shipDateRequest, tenant);
                    shipDateByMethod.put(shippingMethod, response.getDate());
                  }
                }));
      }
    }
    CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
  }

  private ShippingOptionsPayload buildScoreRequestPayload(
      Map<String, LineItemEnrichment> enrichmentByLineItemId,
      ShippingOptionsRequest requestPayload) {
    log.debug("Building shipping request payloads");
    List<LineItem> lineItems = requestPayload.getLineItems();
    String cartId = requestPayload.getCartId();
    List<LineItemScore> lineItemsToAdd = new ArrayList<>();
    for (LineItem lineItem : lineItems) {
      String lineItemId = lineItem.getLineItemId();
      String productKey = lineItem.getProductKey();
      ShippingAddress shipToAddress = lineItem.getShipToAddress();
      String fulfillmentLocationId = lineItem.getFulfillmentLocationId();
      String productTypeId = lineItem.getProductTypeId();
      LineItemEnrichment enrichment = enrichmentByLineItemId.get(lineItemId);
      ZoneScore zoneScore =
          ShippingScoreRequestBuilder.buildZoneScore(
              enrichment.getZone(), enrichment.getCostVerboseValue(), shipToAddress);
      LineItemScore lineItemScore =
          ShippingScoreRequestBuilder.buildLineItemScore(
              lineItemId,
              productKey,
              productTypeId,
              fulfillmentLocationId,
              Arrays.asList(zoneScore));
      lineItemsToAdd.add(lineItemScore);
    }
    ShippingOptionsPayload result =
        ShippingScoreRequestBuilder.buildScoreRequest(cartId, lineItemsToAdd);
    log.debug("Shipping request: {}", result);
    return result;
  }

  private ShippingOptionsPayload callShippingPriceWithEligibility(
      ShippingOptionsPayload scoreRequestPayload, String tenant) {
    log.debug("Calling shipping price with eligibility");
    return backboneService.getShippingPriceWithEligibility(scoreRequestPayload, tenant);
  }

  private void populateCostVerboseValues(Map<String, LineItemEnrichment> enrichmentByLineItemId) {
    log.debug("Populating cost verbose values");
    for (LineItemEnrichment enrichment : enrichmentByLineItemId.values()) {
      JsonNode jsonResponse = enrichment.getCostVerboseResponse();
      String value = null;
      if (jsonResponse != null && jsonResponse.isArray() && !jsonResponse.isEmpty()) {
        String rawValue = jsonResponse.get(0).path("value").asText(null);
        if (rawValue != null) {
          value = String.valueOf(new BigDecimal(rawValue).intValue());
        }
      }
      // Default value if none exists
      enrichment.setCostVerboseValue(value != null ? value : "1");
    }
  }

  // Fires one backbone call per line item concurrently, then blocks until all complete.
  private void callCostVerbose(
      Map<String, CostVerboseRequest> costVerboseRequestMap,
      Map<String, LineItemEnrichment> enrichmentByLineItemId,
      String tenant) {
    log.debug("Fetching cost verbose pricing concurrently");
    List<CompletableFuture<Void>> futures = new ArrayList<>();
    for (Map.Entry<String, CostVerboseRequest> entry : costVerboseRequestMap.entrySet()) {
      futures.add(
          CompletableFuture.runAsync(
              () -> {
                JsonNode verbose =
                    backboneService.getPricingVerbose(entry.getKey(), entry.getValue(), tenant);
                enrichmentByLineItemId.get(entry.getKey()).setCostVerboseResponse(verbose);
                log.debug("Cost verbose response for lineItemId {}: {}", entry.getKey(), verbose);
              }));
    }
    CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
  }

  // Fires one backbone call per line item concurrently, then blocks until all complete.
  private void callPostCodeZone(
      Map<String, String> requestMap,
      Map<String, LineItemEnrichment> enrichmentByLineItemId,
      String tenant) {
    log.debug("Fetching zones by postal code concurrently");
    List<CompletableFuture<Void>> futures = new ArrayList<>();
    for (Map.Entry<String, String> entry : requestMap.entrySet()) {
      futures.add(
          CompletableFuture.runAsync(
              () -> {
                String postalCode = entry.getValue();
                PostCodeZoneResponse postCodeZoneResponse =
                    backboneService.getZoneByPostalCode(entry.getKey(), postalCode, tenant);
                enrichmentByLineItemId.get(entry.getKey()).setZone(postCodeZoneResponse.getZone());
              }));
    }
    CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
  }

  private Map<String, String> getPostCodes(ShippingOptionsRequest request) {
    log.debug("Extracting postal codes from request payload");
    List<LineItem> lineItems = request.getLineItems();
    final Map<String, String> resultMap = new HashMap<>();
    for (LineItem lineItem : lineItems) {
      String lineItemId = lineItem.getLineItemId();
      String postalCode = lineItem.getShipToAddress().getPostalCode();
      resultMap.put(lineItemId, postalCode);
      log.debug("Postal code for lineItemId {}: {}", lineItemId, postalCode);
    }
    return resultMap;
  }

  private Map<String, String> getSkuToAttributeMap() {
    log.debug("Fetching cost verbose attributes against SKUs");
    // TODO: Fetch skuToAttribute map from Custom object
    return Map.of("CIM-YJ665W8C", "Total boxes", DEFAULT, "Total boxes");
  }

  private Map<String, CostVerboseRequest> buildCostVerbosePayloads(
      ShippingOptionsRequest request, Map<String, String> skuToShippingVerboseAttribute) {
    log.debug("Building cost verbose payloads");
    final Map<String, CostVerboseRequest> resultMap = new HashMap<>();
    List<LineItem> lineItems = request.getLineItems();
    for (LineItem lineItem : lineItems) {
      String productId = lineItem.getProductId();
      String lineItemId = lineItem.getLineItemId();
      String mcpSku = lineItem.getMcpSku();
      Integer quantity = lineItem.getQuantity();
      List<VariableAttribute> variableAttributes = lineItem.getVariableAttributes();
      String attribute = skuToShippingVerboseAttribute.get(mcpSku);
      if (attribute == null) {
        attribute = skuToShippingVerboseAttribute.get(DEFAULT);
      }
      CostVerboseRequest costVerboseRequest =
          CostVerboseRequestBuilder.buildCostVerboseRequest(
              productId,
              quantity,
              mcpSku,
              variableAttributes,
              Collections.singletonList(attribute));
      log.debug("Cost verbose payload: {}", costVerboseRequest);
      resultMap.put(lineItemId, costVerboseRequest);
    }
    return resultMap;
  }

  // Per-line-item fields are each written by exactly one concurrent phase (cost verbose,
  // zone, tax, ship date) and read back later once all phases have joined.
  @Getter
  @Setter
  private static class LineItemEnrichment {
    private JsonNode costVerboseResponse;
    private String costVerboseValue;
    private String zone;
    private JsonNode taxData;
    private final Map<String, String> shipDates = new ConcurrentHashMap<>();
  }
}
