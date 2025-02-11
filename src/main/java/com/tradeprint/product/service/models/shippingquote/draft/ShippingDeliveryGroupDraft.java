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
public class ShippingDeliveryGroupDraft {
  private String deliveryGroupCorrelationId;
  private ShippingDetailsDraft shippingDetails;
  private List<ShippingQuoteItemDraft> items;
}
