package com.tradeprint.product.service.models.pricing.website;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Represents shipping details associated with pricing information. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PriceShippingDetail {
  private String eCommerceDeliveryOptionId;
  private PriceAddress destinationAddress;
}
