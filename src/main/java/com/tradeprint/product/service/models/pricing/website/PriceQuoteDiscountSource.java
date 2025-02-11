package com.tradeprint.product.service.models.pricing.website;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents the details of a discount source used in price quotes, including promotion details and
 * discount targets.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PriceQuoteDiscountSource {

  private String promotionId;
  private String discountSourceId;
  private List<PriceQuoteDiscountTarget> discountTargets;
  private String deliveryMethodType;
  private String amountSavedTaxed;
  private String amountSavedUntaxed;
  private String couponCode;
}
