package com.tradeprint.product.service.models.pricing.website;

import com.tradeprint.product.service.models.discount.DiscountSource;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Represents an item with its associated pricing details and tax information. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PriceItem {

  private String itemCorrelationId;
  private PriceResource resource;
  private PriceQuoteResultSummary itemQuoteResultSummary;
  private PriceItemPriceBreakdown itemPriceBreakdown;
  private PriceFields shippingDistributionTotal;
  private PriceTaxInfo itemTaxInfo;
  private PriceTaxInfo shippingItemTaxInfo;
  private List<Map<String, Object>> resourceSelections;
  private ShippingPrice shippingCost;
  private List<DiscountSource> discountSources;
}
