package com.tradeprint.product.service.models.pricing.website;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Represents the tax classification for a product or service. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TaxClassification {

  private String source;
  private String value;
}
