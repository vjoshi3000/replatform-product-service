package com.tradeprint.product.service.models.pricing.website;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Represents an address used for pricing purposes. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PriceAddress {

  private String countryCode;
  private String state;
  private String city;
  private String postalCode;
  private Boolean isPOBox;
  private String country;
}
