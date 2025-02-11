package com.tradeprint.product.service.models.pricing.website;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Represents a resource associated with pricing information. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PriceResource {

  private String resourceId;
  private String resourceType;
  private Integer resourceVersion;
}
