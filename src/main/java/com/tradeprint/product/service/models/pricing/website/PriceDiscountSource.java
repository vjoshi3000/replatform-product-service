package com.tradeprint.product.service.models.pricing.website;

import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents details about the source of a discount including its targets, delivery method details,
 * and amount saved.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PriceDiscountSource {

  private String discountSourceId;
  private List<PriceApplies> discountTargets;
  private String deliveryMethodType;
  private Map<String, PriceDeliveryMethodDetail> deliveryMethodDetails;
  private String amountSavedTaxed;
  private String amountSavedUntaxed;
}
