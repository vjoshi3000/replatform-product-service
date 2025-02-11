package com.tradeprint.product.service.models.shippingquote;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShippingDeliveryGroup {
  private String deliveryGroupCorrelationId;
  private List<DeliveryOptionPriceQuote> eCommerceDeliveryOptions;
}
