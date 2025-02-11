package com.tradeprint.product.service.models.pricing.website;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents the target details for a discount applied in price quotes, including the type of
 * discount and its applicable items.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PriceQuoteDiscountTarget {

  private String type;
  private List<String> appliesTo;
}
