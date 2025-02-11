package com.tradeprint.product.service.models.shippingquote;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeliveryOptionPriceQuote {
  private String eCommerceDeliveryOptionId;
  private WebsitePrice shippingPrice;
}
