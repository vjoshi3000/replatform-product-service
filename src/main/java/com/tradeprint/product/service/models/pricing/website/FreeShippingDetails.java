package com.tradeprint.product.service.models.pricing.website;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Represents the details for free shipping eligibility and conditions. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class FreeShippingDetails {

  private String orderThreshold;
  private String amountToFree;
  private Boolean includesTax;
}
