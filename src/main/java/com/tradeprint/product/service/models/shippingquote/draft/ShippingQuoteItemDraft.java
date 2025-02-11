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
public class ShippingQuoteItemDraft {
  private String itemCorrelationId;
  private ResourceDraft resource;
  private List<ResourceSelection> resourceSelections;
}
