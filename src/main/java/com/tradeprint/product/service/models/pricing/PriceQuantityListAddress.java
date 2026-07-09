package com.tradeprint.product.service.models.pricing;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PriceQuantityListAddress {

  @JsonProperty("PostalCode")
  private String postalCode;

  @JsonProperty("CountryCode")
  private String countryCode;

  @JsonProperty("IsPostOfficeBox")
  private Boolean isPostOfficeBox;

  @JsonProperty("AddressType")
  private String addressType;
}
