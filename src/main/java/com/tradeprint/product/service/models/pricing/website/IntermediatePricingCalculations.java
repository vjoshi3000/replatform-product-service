package com.tradeprint.product.service.models.pricing.website;

import com.tradeprint.product.service.models.config.NameValuePair;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Represents intermediate pricing calculations, including price details and associated values. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class IntermediatePricingCalculations {

  private NameValuePair priceNameValuePair;
  private PriceFields prices;
}
