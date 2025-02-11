package com.tradeprint.product.service.models.shippingquote.draft;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShippingDetailsDraft {
  private WebsitePricingAddressDraft destinationAddress;
  private List<DeliveryOptionDraft> ecommerceDeliveryOptions;
}
