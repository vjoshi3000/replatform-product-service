package com.tradeprint.product.service.models.shippingquote;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebsitePrice {
  private String taxed;
  private String untaxed;
  private String discountedTaxed;
  private String discountedUntaxed;
}
