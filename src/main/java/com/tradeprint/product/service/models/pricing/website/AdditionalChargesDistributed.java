package com.tradeprint.product.service.models.pricing.website;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents additional charges that are distributed, including the type of charge and the total
 * amount.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AdditionalChargesDistributed {

  private String type;
  private PriceFields chargeTotal;
}
