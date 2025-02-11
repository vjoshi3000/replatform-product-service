package com.tradeprint.product.service.models.pricing.website;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Represents the response to a pricing request in the website pricing system. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class WebsitePricingResponse {

  private String currency;
  private PriceFields quoteTotal;
  private PriceQuoteResultSummary quoteResultSummary;
  private List<PriceDeliveryGroup> deliveryGroups;
  private List<PriceQuoteDiscountSource> discountSources;
}
