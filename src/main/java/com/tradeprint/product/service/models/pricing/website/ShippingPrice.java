package com.tradeprint.product.service.models.pricing.website;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Represents the price details for shipping. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ShippingPrice {

  private String currency;
  private Double amount;
}
