package com.tradeprint.product.service.models.pricing.website;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents the summary of a price quote result, including its readiness for checkout and any
 * applicable reasons for unready status.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PriceQuoteResultSummary {

  private Boolean checkoutReady;
  private List<String> appliesTo;
  private List<String> checkoutUnreadyReasons;
}
