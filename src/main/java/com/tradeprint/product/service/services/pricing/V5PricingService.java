package com.tradeprint.product.service.services.pricing;

import static com.tradeprint.product.service.constant.CommonConstant.ACCOUNT_ID;
import static com.tradeprint.product.service.constant.CommonConstant.MARKET;
import static com.tradeprint.product.service.constant.CommonConstant.MERCHANT;
import static com.tradeprint.product.service.constant.CommonConstant.MERCHANT_NAME;
import static com.tradeprint.product.service.constant.CommonConstant.MERCHANT_PRODUCT;

import com.tradeprint.product.service.exceptions.BusinessException;
import com.tradeprint.product.service.exceptions.ErrorCode;
import com.tradeprint.product.service.models.cartevaluation.CartDeliveryOption;
import com.tradeprint.product.service.models.cartevaluation.CartDeliveryOptionItem;
import com.tradeprint.product.service.models.cartevaluation.CartEvaluationItem;
import com.tradeprint.product.service.models.common.GridPrice;
import com.tradeprint.product.service.models.config.NameValuePair;
import com.tradeprint.product.service.models.pricegrid.DetailedPrice;
import com.tradeprint.product.service.models.pricegrid.DraftAddress;
import com.tradeprint.product.service.models.pricegrid.DraftProduct;
import com.tradeprint.product.service.models.pricegrid.PriceGridRequest;
import com.tradeprint.product.service.models.pricegrid.PriceGridResponse;
import com.tradeprint.product.service.models.pricegrid.PriceGridResponse.ErrorPerQuantity;
import com.tradeprint.product.service.models.pricegrid.PriceGridResponse.PricePerQuantity;
import com.tradeprint.product.service.models.pricegrid.PriceGridResponse.PricePerService;
import com.tradeprint.product.service.models.pricegrid.PriceGridResponse.ServiceInfo;
import com.tradeprint.product.service.models.pricegrid.QunatityDateInfo;
import com.tradeprint.product.service.models.pricing.website.PriceAddress;
import com.tradeprint.product.service.models.pricing.website.PriceDeliveryGroup;
import com.tradeprint.product.service.models.pricing.website.PriceFields;
import com.tradeprint.product.service.models.pricing.website.PriceItem;
import com.tradeprint.product.service.models.pricing.website.PriceResource;
import com.tradeprint.product.service.models.pricing.website.PriceShippingDetail;
import com.tradeprint.product.service.models.pricing.website.WebsitePricingRequest;
import com.tradeprint.product.service.models.pricing.website.WebsitePricingResponse;
import com.tradeprint.product.service.services.configuration.ProductConfigurationService;
import com.tradeprint.product.service.services.edopriceevaluation.CartEdoPriceEvaluationService;
import com.tradeprint.product.service.services.website.WebsitePricingService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Currency;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.stream.Collectors;
import lombok.AllArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
@Slf4j
public class V5PricingService implements PricingService {
  private final WebsitePricingService websitePricingService;
  private final CartEdoPriceEvaluationService cartEdoPriceEvaluationService;
  private final ProductConfigurationService productConfigurationService;
  private final ExecutorService executorService;

  @Override
  @SneakyThrows
  public PriceGridResponse getPriceGrid(PriceGridRequest pricingRequest) {

    List<CartEvaluationItem> cartEvaluationItems =
        getCartEvaluationItemsForProductQuantities(pricingRequest.getProduct());

    List<ErrorPerQuantity> errorPerQuantities = new ArrayList<>();
    // Maps item keys to their corresponding quantities, this helps track the quantity associated
    // with each unique item key.
    Map<String, Integer> itemKeyQuanityMap = new HashMap<>();
    // Maps a generated correlation ID (UUID) to an QunatityDateInfo object (which stores the item's
    // Delivery date and quantity).
    Map<String, QunatityDateInfo> itemCorrelationIdMap = new HashMap<>();

    Iterator<CartEvaluationItem> iterator = cartEvaluationItems.iterator();
    while (iterator.hasNext()) {
      CartEvaluationItem cartEvaluationItem = iterator.next();
      String key = cartEvaluationItem.getKey();
      Integer quantity = cartEvaluationItem.getDeliverableQuantity();

      // Check for null product configuration URL and handle errors
      if (cartEvaluationItem.getProductConfigurationUrl() == null) {
        String errorMessage = "Failed to retrieve configuration for quantity: " + quantity;
        log.error(errorMessage);

        errorPerQuantities.add(
            ErrorPerQuantity.builder().quantity(quantity).error(errorMessage).build());

        iterator.remove();
      }

      itemKeyQuanityMap.put(key, quantity);
    }

    if (cartEvaluationItems.isEmpty()) {
      throw new BusinessException(
          ErrorCode.BAD_REQUEST,
          "Failed to generate ProductConfig URL for the provided selection. Please check your selections.");
    }
    List<CartDeliveryOption> cartDeliveryOptions =
        cartEdoPriceEvaluationService.getDeliveryOptions(
            cartEvaluationItems, pricingRequest.getAddress());

    List<NameValuePair> context =
        List.of(
            new NameValuePair(MERCHANT, MERCHANT_NAME),
            new NameValuePair(MARKET, pricingRequest.getAddress().getCountryCode()));
    List<PriceDeliveryGroup> deliveryGroups =
        cartDeliveryOptions.stream()
            .map(
                deliveryOption ->
                    mapCartDeliveryOptionToPriceDeliveryGroup(
                        deliveryOption,
                        pricingRequest.getAddress(),
                        pricingRequest.getProduct(),
                        itemCorrelationIdMap,
                        itemKeyQuanityMap))
            .collect(Collectors.toList());
    WebsitePricingRequest websitePricingRequest =
        WebsitePricingRequest.builder()
            .accountId(ACCOUNT_ID)
            .context(context)
            .deliveryGroups(deliveryGroups)
            .build();
    WebsitePricingResponse websitePricingResponse =
        websitePricingService.fetchPricingQuotes(websitePricingRequest);
    PriceGridResponse priceGridResponse =
        transformWebsitePricingToPriceGridResponse(websitePricingResponse, itemCorrelationIdMap);

    priceGridResponse.setErrors(errorPerQuantities);
    return priceGridResponse;
  }

  private PriceDeliveryGroup mapCartDeliveryOptionToPriceDeliveryGroup(
      CartDeliveryOption deliveryOption,
      DraftAddress address,
      DraftProduct product,
      Map<String, QunatityDateInfo> itemCorrelationIdMap,
      Map<String, Integer> itemQuantityMap) {

    List<PriceItem> priceItems =
        deliveryOption.getItems().stream()
            .map(
                item ->
                    mapCartDeliveryItemToPriceItem(
                        item, itemQuantityMap, itemCorrelationIdMap, product))
            .collect(Collectors.toList());

    return PriceDeliveryGroup.builder()
        .deliveryGroupCorrelationId(deliveryOption.getName())
        .shippingDetails(
            PriceShippingDetail.builder()
                .destinationAddress(
                    PriceAddress.builder()
                        .countryCode(address.getCountryCode())
                        .postalCode(address.getPostalCode())
                        .build())
                .eCommerceDeliveryOptionId(deliveryOption.getId())
                .build())
        .items(priceItems)
        .build();
  }

  private PriceItem mapCartDeliveryItemToPriceItem(
      CartDeliveryOptionItem item,
      Map<String, Integer> itemQuantityMap,
      Map<String, QunatityDateInfo> itemCorrelationIdMap,
      DraftProduct product) {
    String randomId = UUID.randomUUID().toString();
    Integer quantity = itemQuantityMap.get(item.getKey());
    String date = item.getDates().get(0);
    itemCorrelationIdMap.put(
        randomId, QunatityDateInfo.builder().shippingDate(date).quantity(quantity).build());

    return PriceItem.builder()
        .itemCorrelationId(randomId)
        .resource(
            PriceResource.builder()
                .resourceId(product.getKey())
                .resourceType(MERCHANT_PRODUCT)
                .resourceVersion(product.getVersion())
                .build())
        .resourceSelections(mapSelectionsToResource(product.getSelections(), quantity))
        .build();
  }

  private PriceGridResponse transformWebsitePricingToPriceGridResponse(
      WebsitePricingResponse websitePricingResponse,
      Map<String, QunatityDateInfo> itemCorrelationIdMap) {
    {
      String currency = websitePricingResponse.getCurrency();
      List<PricePerService> pricePerServices = new ArrayList<>();

      websitePricingResponse
          .getDeliveryGroups()
          .forEach(
              deliveryGroup -> {
                List<PricePerQuantity> pricePerQuantities = new ArrayList<>();
                ServiceInfo serviceInfo =
                    ServiceInfo.builder()
                        .name(deliveryGroup.getDeliveryGroupCorrelationId())
                        .id(deliveryGroup.getECommerceDeliveryOptionId())
                        .build();

                deliveryGroup
                    .getItems()
                    .forEach(
                        item -> {
                          DetailedPrice detailedPrice =
                              DetailedPrice.builder()
                                  .unitPrice(
                                      getAmount(
                                          item.getItemPriceBreakdown()
                                              .getUnitItemTotalExcludingCharges()
                                              .getDiscountedUntaxed(),
                                          currency))
                                  .listPrice(
                                      getPrice(
                                          item.getItemPriceBreakdown()
                                              .getItemTotalExcludingCharges(),
                                          currency))
                                  .discountedPrice(
                                      getDiscountedPrice(
                                          item.getItemPriceBreakdown()
                                              .getItemTotalExcludingCharges(),
                                          currency))
                                  .build();
                          Integer quantity =
                              itemCorrelationIdMap.get(item.getItemCorrelationId()).getQuantity();
                          String date =
                              itemCorrelationIdMap
                                  .get(item.getItemCorrelationId())
                                  .getShippingDate();
                          PricePerQuantity pricePerQuantity =
                              PricePerQuantity.builder()
                                  .quantity(quantity)
                                  .price(detailedPrice)
                                  .expectedDeliveryDate(date)
                                  .build();
                          pricePerQuantities.add(pricePerQuantity);
                        });
                PricePerService pricePerService =
                    PricePerService.builder()
                        .pricePerQuantity(pricePerQuantities)
                        .service(serviceInfo)
                        .build();
                pricePerServices.add(pricePerService);
              });
      // Sorting based on the earliest expectedDeliveryDate in each PricePerService
      pricePerServices.sort(
          Comparator.comparing(
              service ->
                  service.getPricePerQuantity().stream()
                      .map(PricePerQuantity::getExpectedDeliveryDate)
                      .min(Comparator.naturalOrder())
                      .orElse(""),
              Comparator.reverseOrder()));
      return PriceGridResponse.builder()
          .pricePerService(pricePerServices)
          .currency(currency)
          .build();
    }
  }

  public List<CartEvaluationItem> getCartEvaluationItemsForProductQuantities(
      DraftProduct productConfiguration) throws BusinessException {
    List<Callable<CartEvaluationItem>> tasks = new ArrayList<>();
    productConfiguration
        .getQuantities()
        .forEach(
            quantity -> {
              tasks.add(
                  () -> {
                    return getCartEvaluationItemForProduct(productConfiguration, quantity);
                  });
            });

    try {
      List<Future<CartEvaluationItem>> results = executorService.invokeAll(tasks);
      List<CartEvaluationItem> configurationResults = new ArrayList<>();
      for (Future<CartEvaluationItem> future : results) {
        try {
          CartEvaluationItem item = future.get();
          if (item != null) {
            configurationResults.add(item);
          }
        } catch (Exception e) {
          log.error("Error processing configuration task: {}", e.getMessage(), e);
          throw new BusinessException(ErrorCode.SERVER_ERROR, "Unexpected error occurred");
        }
      }
      return configurationResults;
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      log.error("Task interrupted: {}", e.getMessage(), e);
      throw new BusinessException(ErrorCode.SERVER_ERROR, "Task was interrupted");
    }
  }

  private CartEvaluationItem getCartEvaluationItemForProduct(
      DraftProduct productConfiguration, int quantity) {

    String configURL =
        productConfigurationService.getProductConfigurationURL(
            productConfiguration.getSelections(),
            productConfiguration.getKey(),
            productConfiguration.getVersion(),
            quantity);

    return CartEvaluationItem.builder()
        .productConfigurationUrl(configURL)
        .deliverableQuantity(quantity)
        .productVersion(productConfiguration.getVersion())
        .key(UUID.randomUUID().toString())
        .build();
  }

  private GridPrice getPrice(PriceFields priceFields, String currencyCode) {
    return GridPrice.builder()
        .net(getAmount(priceFields.getUntaxed(), currencyCode))
        .gross(getAmount(priceFields.getTaxed(), currencyCode))
        .tax(getTaxedAmount(priceFields.getUntaxed(), priceFields.getTaxed(), currencyCode))
        .build();
  }

  private GridPrice getDiscountedPrice(PriceFields priceFields, String currencyCode) {
    return GridPrice.builder()
        .net(getAmount(priceFields.getDiscountedUntaxed(), currencyCode))
        .gross(getAmount(priceFields.getDiscountedTaxed(), currencyCode))
        .tax(
            getTaxedAmount(
                priceFields.getDiscountedUntaxed(), priceFields.getDiscountedTaxed(), currencyCode))
        .build();
  }

  private Long getAmount(String amount, String currencyCode) {
    int fractionDigits = Currency.getInstance(currencyCode).getDefaultFractionDigits();
    return BigDecimal.valueOf(Double.valueOf(amount))
        .multiply(BigDecimal.valueOf(Math.pow(10, fractionDigits)))
        .setScale(0, RoundingMode.DOWN)
        .longValue();
  }

  private Long getTaxedAmount(String net, String gross, String currencyCode) {
    Long netAmount = getAmount(net, currencyCode);
    Long grossAmount = getAmount(gross, currencyCode);
    return grossAmount - netAmount;
  }

  private List<Map<String, Object>> mapSelectionsToResource(
      Map<String, Object> selections, int quantity) {
    List<Map<String, Object>> s =
        selections.entrySet().stream()
            .map(entry -> Map.of("name", entry.getKey(), "value", entry.getValue()))
            .collect(Collectors.toList());
    s.add(Map.of("name", "Quantity", "value", quantity));
    return s;
  }
}
