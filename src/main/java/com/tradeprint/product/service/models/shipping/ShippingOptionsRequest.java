package com.tradeprint.product.service.models.shipping;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShippingOptionsRequest {
  private String cartId;
  private List<LineItem> lineItems;
}
