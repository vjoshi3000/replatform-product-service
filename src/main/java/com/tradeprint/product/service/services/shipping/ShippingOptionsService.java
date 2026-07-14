package com.tradeprint.product.service.services.shipping;

import static com.tradeprint.product.service.constant.CommonConstant.DEFAULT;

import com.fasterxml.jackson.databind.JsonNode;
import com.tradeprint.product.service.models.shipping.CostVerboseRequest;
import com.tradeprint.product.service.models.shipping.LineItem;
import com.tradeprint.product.service.models.shipping.LineItemScore;
import com.tradeprint.product.service.models.shipping.PostCodeZoneResponse;
import com.tradeprint.product.service.models.shipping.RecalculateArrivalDateResponse;
import com.tradeprint.product.service.models.shipping.ShipDateRequest;
import com.tradeprint.product.service.models.shipping.ShippingAddress;
import com.tradeprint.product.service.models.shipping.ShippingInfo;
import com.tradeprint.product.service.models.shipping.ShippingOptionsRequest;
import com.tradeprint.product.service.models.shipping.ShippingOptionsResponse;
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
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class ShippingOptionsService implements ShippingService {

  private final BackboneService backboneService;

  @Override
  public ShippingOptionsResponse getShippingOptions(ShippingOptionsRequest request, String tenant) {
    log.info("Fetching shipping options for tenant: {}, cartId: {}", tenant, request.getCartId());

    Map<String, String> skuToAttribute = getSkuToAttributeMap();
    Map<String, CostVerboseRequest> costVerboseRequestMap =
        buildCostVerbosePayloads(request, skuToAttribute);

    Map<String, JsonNode> costVerboseResponseMap = new HashMap<>();
    for (Map.Entry<String, CostVerboseRequest> entry : costVerboseRequestMap.entrySet()) {
      JsonNode verbose =
          backboneService.getPricingVerbose(entry.getKey(), entry.getValue(), tenant);
      costVerboseResponseMap.put(entry.getKey(), verbose);
      log.debug("Cost verbose response for lineItemId {}: {}", entry.getKey(), verbose);
    }

    Map<String, String> postalCodeRequestMap = getPostCodes(request);
    Map<String, String> zoneResponseMap = callPostCodeZone(postalCodeRequestMap, tenant);

    final Map<String, String> costVerboseData = evaluateCostVerbose(costVerboseResponseMap);

    final ShippingOptionsResponse scoreRequestPayload =
        buildScoreRequestPayload(zoneResponseMap, costVerboseData, request);
    ShippingOptionsResponse shippingPriceResponse =
        backboneService.getShippingPriceWithEligibility(scoreRequestPayload, tenant);

    final Map<String, Map<String, String>> shipDateMap =
        callShipDate(request, shippingPriceResponse, tenant);

    final Map<String, JsonNode> shippingTaxMap =
        callShippingTax(request, shippingPriceResponse, tenant);

    return assembleShippingResponse(shippingPriceResponse, shippingTaxMap, shipDateMap);
  }

  private ShippingOptionsResponse assembleShippingResponse(
      ShippingOptionsResponse shippingResponse,
      Map<String, JsonNode> shippingTaxData,
      Map<String, Map<String, String>> shipDateData) {
    log.debug("Assemble Shipping response ... ");
    List<LineItemScore> lineItems = shippingResponse.getLineItem();
    if (lineItems == null) {
      return shippingResponse;
    }
    for (LineItemScore lineItem : lineItems) {
      String lineItemId = lineItem.getLineItemId();
      List<ZoneScore> zonescore = lineItem.getZonescore();
      if (zonescore == null) {
        continue;
      }
      List<ZoneScore> filteredZonescore =
          zonescore.stream()
              .filter(zoneScore -> zoneScore.getShippngInfoList() != null)
              .collect(Collectors.toList());
      JsonNode taxData = shippingTaxData.get(lineItemId);
      compareAndMergeShippingTax(filteredZonescore, taxData);
      Map<String, String> shipDate = shipDateData.get(lineItemId);
      compareAndMergeShipDate(filteredZonescore, shipDate);
      lineItem.setZonescore(filteredZonescore);
    }
    return shippingResponse;
  }

  private List<String> getShippingMethodNames(ShippingOptionsResponse shippingResponse) {
    List<String> shippingMethodNames = new ArrayList<>();
    List<LineItemScore> lineItems = shippingResponse.getLineItem();
    if (lineItems == null) {
      return shippingMethodNames;
    }
    for (LineItemScore lineItemScore : lineItems) {
      List<ZoneScore> zoneScores = lineItemScore.getZonescore();
      if (zoneScores == null) {
        continue;
      }
      for (ZoneScore zoneScore : zoneScores) {
        List<ShippingInfo> shpInfoList = zoneScore.getShippngInfoList();
        if (shpInfoList == null) {
          continue;
        }
        for (ShippingInfo shpInfo : shpInfoList) {
          String shippingMethod = shpInfo.getShippingMethod();
          if (!shippingMethodNames.contains(shippingMethod)) {
            shippingMethodNames.add(shippingMethod);
          }
        }
      }
    }
    return shippingMethodNames;
  }

  private Map<String, JsonNode> callShippingTax(
      ShippingOptionsRequest requestPayload,
      ShippingOptionsResponse shippingResponse,
      String tenant) {
    log.debug("Calling Shipping Tax ... ");
    final Map<String, JsonNode> resultMap = new HashMap<>();
    List<String> shippingMethodNames = getShippingMethodNames(shippingResponse);
    for (LineItem lineItem : requestPayload.getLineItems()) {
      String lineItemId = lineItem.getLineItemId();
      String currency = lineItem.getCurrency();
      ShippingAddress shipToAddress = lineItem.getShipToAddress();
      TaxAddress taxAddress =
          ShippingJsonRequestBuilder.buildTaxAddress(
              shipToAddress.getPostalCode(), shipToAddress.getCountryCode());

      ShippingTaxDraftRequest taxDraftRequest =
          ShippingTaxDraftRequest.builder()
              .currency(currency)
              .shipToAddress(taxAddress)
              .shippingMethodNames(shippingMethodNames)
              .build();

      log.debug("Shipping Tax request : {}", taxDraftRequest);

      try {
        JsonNode response =
            backboneService.getShippingTaxDraft(lineItemId, taxDraftRequest, tenant);
        resultMap.put(lineItemId, response);
      } catch (Exception e) {
        log.error(e.getMessage(), e);
      }
    }
    return resultMap;
  }

  private void compareAndMergeShippingTax(List<ZoneScore> zoneScores, JsonNode taxData) {
    if (zoneScores == null || taxData == null || taxData.isNull()) {
      return;
    }
    for (ZoneScore zoneScore : zoneScores) {
      List<ShippingInfo> shippingInfoList = zoneScore.getShippngInfoList();
      if (shippingInfoList == null) {
        continue;
      }
      for (JsonNode taxNode : taxData) {
        JsonNode shippingMethodIdNode = taxNode.get("shippingMethodId");
        if (shippingMethodIdNode == null || shippingMethodIdNode.isNull()) {
          continue;
        }
        String taxShippingMethod = shippingMethodIdNode.asText();
        for (ShippingInfo shippingInfo : shippingInfoList) {
          String shippingMethod = shippingInfo.getShippingMethod();
          if (shippingMethod == null || !shippingMethod.equalsIgnoreCase(taxShippingMethod)) {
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
  }

  private void compareAndMergeShipDate(
      List<ZoneScore> zoneScores, Map<String, String> shipDateData) {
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

  private LineItem getLineItemFromRequest(
      ShippingOptionsRequest requestPayload, String lineItemId) {
    return requestPayload.getLineItems().stream()
        .filter(lineItem -> lineItemId.equals(lineItem.getLineItemId()))
        .findFirst()
        .orElse(null);
  }

  private ShipDateRequest getShipDateCallRequest(
      ShippingOptionsRequest requestPayload, LineItemScore lineItemScore) {
    LineItem lineItemFromRequest =
        getLineItemFromRequest(requestPayload, lineItemScore.getLineItemId());

    ShippingAddress address = null;
    List<ZoneScore> zonescore = lineItemScore.getZonescore();
    if (zonescore != null && !zonescore.isEmpty()) {
      address = zonescore.get(0).getAddress();
    }

    return ShipDateRequest.builder()
        .productKey(lineItemFromRequest.getProductKey())
        .quantity(lineItemFromRequest.getQuantity())
        .variableAttributes(
            ShippingJsonRequestBuilder.transformVariableAttribute(
                lineItemFromRequest.getVariableAttributes()))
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

  private Map<String, Map<String, String>> callShipDate(
      ShippingOptionsRequest requestPayload,
      ShippingOptionsResponse shippingResponseData,
      String tenant) {
    log.debug("Calling ship date recalculation ... ");
    final Map<String, Map<String, String>> resultMap = new HashMap<>();
    List<LineItemScore> lineItems = shippingResponseData.getLineItem();
    if (lineItems == null || lineItems.isEmpty()) {
      return resultMap;
    }
    for (LineItemScore lineItemScore : lineItems) {
      String lineItemId = lineItemScore.getLineItemId();
      List<ZoneScore> zoneScores = lineItemScore.getZonescore();
      if (zoneScores == null || zoneScores.isEmpty()) {
        continue;
      }
      List<ShippingInfo> shpInfoList = zoneScores.get(0).getShippngInfoList();
      if (shpInfoList == null || shpInfoList.isEmpty()) {
        continue;
      }
      Map<String, String> shipDateByMethod = new HashMap<>();
      for (ShippingInfo shpInfo : shpInfoList) {
        ShipDateRequest shipDateRequest = getShipDateCallRequest(requestPayload, lineItemScore);
        String shippingMethod = shpInfo.getShippingMethod();
        List<String> carrierServiceKey = shpInfo.getCarrierServiceKey();
        if (carrierServiceKey == null || carrierServiceKey.isEmpty()) {
          shipDateByMethod.put(shippingMethod, shipDateRequest.getDeliveryDateFromPricing());
        } else {
          shipDateRequest.setCarrierServiceKeys(carrierServiceKey);
          log.debug("RecalculateArrivalDate Request : {}", shipDateRequest);
          RecalculateArrivalDateResponse response =
              backboneService.recalculateArrivalDate(
                  lineItemId, shippingMethod, shipDateRequest, tenant);
          shipDateByMethod.put(shippingMethod, response.getDate());
        }
      }
      resultMap.put(lineItemId, shipDateByMethod);
    }
    return resultMap;
  }

  private ShippingOptionsResponse buildScoreRequestPayload(
      Map<String, String> zoneData,
      Map<String, String> costVerboseData,
      ShippingOptionsRequest requestPayload) {
    log.debug("Building Shipping Request payloads ... ");
    List<LineItem> lineItems = requestPayload.getLineItems();
    String cartId = requestPayload.getCartId();
    List<LineItemScore> lineItemsToAdd = new ArrayList<>();
    for (LineItem lineItem : lineItems) {
      String lineItemId = lineItem.getLineItemId();
      String productKey = lineItem.getProductKey();
      ShippingAddress shipToAddress = lineItem.getShipToAddress();
      String fulfillmentLocationId = lineItem.getFulfillmentLocationId();
      String productTypeId = lineItem.getProductTypeId();
      ZoneScore zoneScore =
          ShippingJsonRequestBuilder.buildScoreShippingPricingZone(
              zoneData.get(lineItemId), costVerboseData.get(lineItemId), shipToAddress);
      LineItemScore lineItemScore =
          ShippingJsonRequestBuilder.buildScoreShippingPricingLineItem(
              lineItemId,
              productKey,
              productTypeId,
              fulfillmentLocationId,
              Arrays.asList(zoneScore));
      lineItemsToAdd.add(lineItemScore);
    }
    ShippingOptionsResponse result =
        ShippingJsonRequestBuilder.buildScoreShippingPriceRequest(cartId, lineItemsToAdd);
    log.debug("Shipping Request : {}", result);
    return result;
  }

  private Map<String, String> evaluateCostVerbose(Map<String, JsonNode> costVerboseResponseMap) {
    log.debug("Evaluating cost verbose payloads");
    final Map<String, String> resultMap = new HashMap<>();
    for (Map.Entry<String, JsonNode> entry : costVerboseResponseMap.entrySet()) {
      JsonNode jsonResponse = entry.getValue();
      if (jsonResponse != null && jsonResponse.isArray() && !jsonResponse.isEmpty()) {
        String value = jsonResponse.get(0).path("value").asText(null);
        if (value != null) {
          value = String.valueOf(new BigDecimal(value).intValue());
          resultMap.put(entry.getKey(), value);
        }
      }

      // Default value if none exists
      resultMap.putIfAbsent(entry.getKey(), "1");
    }
    return resultMap;
  }

  private Map<String, String> callPostCodeZone(Map<String, String> requestMap, String tenant) {
    log.debug("Call Postcode to zone asynchronously ... ");
    final Map<String, String> resultMap = new HashMap<>();
    for (Map.Entry<String, String> entry : requestMap.entrySet()) {
      String postalCode = entry.getValue();
      PostCodeZoneResponse postCodeZoneResponse =
          backboneService.getZoneByPONumber(entry.getKey(), postalCode, tenant);
      resultMap.put(entry.getKey(), postCodeZoneResponse.getZone());
    }
    return resultMap;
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
    log.debug("Building Cost Verbose payloads ... ");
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
      if (log.isDebugEnabled()) {
        log.debug("Cost verbose payload : {}", costVerboseRequest);
      }
      resultMap.put(lineItemId, costVerboseRequest);
    }
    return resultMap;
  }
}
