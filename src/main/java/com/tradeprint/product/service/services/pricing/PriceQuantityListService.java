package com.tradeprint.product.service.services.pricing;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tradeprint.product.service.exceptions.BusinessException;
import com.tradeprint.product.service.exceptions.Details;
import com.tradeprint.product.service.exceptions.ErrorCode;
import com.tradeprint.product.service.models.config.NameValuePair;
import com.tradeprint.product.service.models.pricing.BackbonePriceQuantityListResponse;
import com.tradeprint.product.service.models.pricing.BackboneShippingMethodPricingRequest;
import com.tradeprint.product.service.models.pricing.PriceQuantityListRequest;
import com.tradeprint.product.service.models.pricing.PriceQuantityListResponse;
import com.tradeprint.product.service.services.BackboneService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class PriceQuantityListService {

  private static final String PRICE_QUANTITY_LIST_KEY = "pricing:quantity-list:";

  private final BackboneService backboneService;
  private final RedisTemplate<String, String> redisTemplate;
  private final ObjectMapper mapper = new ObjectMapper();

  @Value("${pricing.quantity-list.invalid-cache-ttl-seconds:43200}")
  private long invalidSelectionTtlSeconds;

  public PriceQuantityListResponse getPriceQuantityList(
      PriceQuantityListRequest request, String tenant) {

    String hashValue = generateHash(request.getVariableAttributes());

    String redisKey = PRICE_QUANTITY_LIST_KEY + hashValue;

    String cachedInvalidResult = redisTemplate.opsForValue().get(redisKey);
    if (cachedInvalidResult != null) {
      // Cache hit → skip API call, replay the same invalid-combination response
      log.info(
          "Skipping pricing call — invalid combination found in Redis for hash: {}", hashValue);
      throw toBusinessException(cachedInvalidResult);
    }

    // Cache miss → valid selection, call pricing API
    log.info("Hash not found for key {}, valid combination — calling BB endpoint.", redisKey);

    BackbonePriceQuantityListResponse backboneResponse;
    try {
      backboneResponse = backboneService.getPriceQuantityList(request, tenant);
    } catch (BusinessException e) {
      int statusCode = e.getErrorCode() != null ? e.getErrorCode().getCode() : e.getStatusCode();
      if (!isValidAttributeSelection(statusCode)) {
        log.info("Attribute combination is invalid; storing in Redis.");
        redisTemplate
            .opsForValue()
            .set(redisKey, toCacheValue(e), Duration.ofSeconds(invalidSelectionTtlSeconds));
        log.info(
            "Successfully stored hash {} in Redis for {} seconds.",
            hashValue,
            invalidSelectionTtlSeconds);
      }
      throw e;
    }

    return getConsolidatedShipResponse(request, backboneResponse, tenant);
  }

  @SneakyThrows
  private PriceQuantityListResponse getConsolidatedShipResponse(
      PriceQuantityListRequest request,
      BackbonePriceQuantityListResponse priceResult,
      String tenant) {

    PriceQuantityListResponse priceQuantityListResponse = null;
    if (priceResult.getPriceTier() != null) {
      BackboneShippingMethodPricingRequest shippingMethodPricingRequest =
          new BackboneShippingMethodPricingRequest();
      shippingMethodPricingRequest.setQuantityPriceTier(
          toQuantityPriceTier(priceResult.getPriceTier()));
      shippingMethodPricingRequest.setProductTypeId(priceResult.getProductTypeId());
      shippingMethodPricingRequest.setFulfillmentLocationId(priceResult.getFulfillerLocation());
      shippingMethodPricingRequest.setRequestDateTime(request.getRequestTime());

      priceQuantityListResponse =
          backboneService.getShippingMethodPricing(shippingMethodPricingRequest, tenant);

      priceQuantityListResponse.setFulfillmentLocationId(
          shippingMethodPricingRequest.getFulfillmentLocationId());
      priceQuantityListResponse.setProductTypeId(shippingMethodPricingRequest.getProductTypeId());
    }

    return priceQuantityListResponse;
  }

  private boolean isValidAttributeSelection(int statusCode) {
    return statusCode != 422;
  }

  private String toCacheValue(BusinessException e) {
    try {
      return mapper.writeValueAsString(
          CachedInvalidResult.builder().message(e.getMessage()).details(e.getDetails()).build());
    } catch (JsonProcessingException ex) {
      log.warn("Failed to serialize invalid attribute combination for caching", ex);
      return e.getMessage();
    }
  }

  private BusinessException toBusinessException(String cachedInvalidResult) {
    try {
      CachedInvalidResult cached = mapper.readValue(cachedInvalidResult, CachedInvalidResult.class);
      return new BusinessException(
          ErrorCode.UNPROCESSABLE_ENTITY, cached.getMessage(), cached.getDetails());
    } catch (JsonProcessingException ex) {
      log.warn("Failed to deserialize cached invalid attribute combination", ex);
      return new BusinessException(
          ErrorCode.UNPROCESSABLE_ENTITY, "Invalid attribute combination selected.");
    }
  }

  @Data
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  private static class CachedInvalidResult {
    private String message;
    private Details details;
  }

  private Map<String, BackboneShippingMethodPricingRequest.QuantityPriceTierDetail>
      toQuantityPriceTier(
          Map<String, BackbonePriceQuantityListResponse.PriceTierDetail> priceTier) {
    return priceTier.entrySet().stream()
        .collect(Collectors.toMap(Map.Entry::getKey, e -> toQuantityPriceTierDetail(e.getValue())));
  }

  private BackboneShippingMethodPricingRequest.QuantityPriceTierDetail toQuantityPriceTierDetail(
      BackbonePriceQuantityListResponse.PriceTierDetail detail) {
    return BackboneShippingMethodPricingRequest.QuantityPriceTierDetail.builder()
        .price(toMoney(detail.getPrice()))
        .discountedPrice(toMoney(detail.getDiscountedPrice()))
        .productDiscount(toMoney(detail.getProductDiscount()))
        .productionHour(detail.getProductionHour())
        .priceType(detail.getPriceType())
        .productDiscountId(detail.getProductDiscountId())
        .extraInfo(toExtraInfo(detail.getExtraInfo()))
        .ecommerceDiscountInfo(detail.getEcommerceDiscountInfo())
        .build();
  }

  private BackboneShippingMethodPricingRequest.Money toMoney(
      BackbonePriceQuantityListResponse.Money money) {
    if (money == null) {
      return null;
    }
    return BackboneShippingMethodPricingRequest.Money.builder()
        .centAmount(money.getCentAmount())
        .currencyCode(money.getCurrencyCode())
        .build();
  }

  private BackboneShippingMethodPricingRequest.ExtraInfo toExtraInfo(
      BackbonePriceQuantityListResponse.ExtraInfo extraInfo) {
    if (extraInfo == null) {
      return null;
    }
    return BackboneShippingMethodPricingRequest.ExtraInfo.builder()
        .expressions(extraInfo.getExpressions())
        .build();
  }

  private String generateHash(List<NameValuePair> variableAttributes) {
    try {
      if (variableAttributes == null || variableAttributes.isEmpty()) {
        return null;
      }

      // Sort to make hash order-independent, then serialize to canonical JSON
      List<NameValuePair> sorted = new ArrayList<>(variableAttributes);
      sorted.sort(
          Comparator.comparing(NameValuePair::getName).thenComparing(NameValuePair::getValue));
      String normalized = mapper.writeValueAsString(sorted);

      // Generate SHA-256 hash
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      byte[] hashBytes = digest.digest(normalized.getBytes(StandardCharsets.UTF_8));

      return HexFormat.of().formatHex(hashBytes);

    } catch (Exception e) {
      throw new RuntimeException("Error generating hash for variableAttributes", e);
    }
  }
}
