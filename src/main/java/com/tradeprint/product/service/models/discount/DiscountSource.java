package com.tradeprint.product.service.models.discount;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Represents the Discount Source. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DiscountSource {
  private String promotionId;
  private String discountId;
  private String targetType;
  private String amountSavedTaxed;
  private String amountSavedUntaxed;
}
