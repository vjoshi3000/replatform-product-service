package com.tradeprint.product.service.models.pricing.website;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.JsonNode;
import com.tradeprint.product.service.models.common.Money;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents the details of an applied discount, including amounts before and after the discount,
 * discount configuration, and coupon information.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AppliedDiscountDetails {
  private Money discountAmount;
  private Money preDiscountPrice;
  private Money postDiscountPrice;
  private JsonNode discountValue;
  private String discountConfigId;
  private String deliveryMethodId;
  private String couponCode;
  private String discountType;
}
