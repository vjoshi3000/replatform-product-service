package com.tradeprint.product.service.models.pricing.website;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents the various pricing fields, including taxed and untaxed amounts, as well as their
 * discounted versions.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PriceFields {

  private String taxed;
  private String untaxed;
  private String discountedTaxed;
  private String discountedUntaxed;
}
