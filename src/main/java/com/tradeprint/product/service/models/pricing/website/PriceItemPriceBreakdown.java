package com.tradeprint.product.service.models.pricing.website;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents the detailed breakdown of pricing for an item, including base price, additional
 * charges, and intermediate calculations.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PriceItemPriceBreakdown {

  private PriceFields basePrice;
  private List<IntermediatePricingCalculations> intermediatePricingCalculations;
  private List<AdditionalChargesDistributed> additionalChargesDistributeds;
  private PriceFields itemTotalExcludingCharges;
  private PriceFields itemTotalIncludingCharges;
  private PriceFields unitItemTotalExcludingCharges;
  private PriceFields unitItemTotalIncludingCharges;
}
