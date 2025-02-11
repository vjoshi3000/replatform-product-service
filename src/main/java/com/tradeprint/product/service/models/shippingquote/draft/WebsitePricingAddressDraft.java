package com.tradeprint.product.service.models.shippingquote.draft;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebsitePricingAddressDraft {
  private String countryCode;
  private String postalCode;
  private String city;
  private String state;
}
