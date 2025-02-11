package com.tradeprint.product.service.models.pricing;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Provides pricing detail with item's price and shipping price. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PricingDetail {
  private String currency;
  private List<PriceItemDetail> items;
  private Boolean isTargetFound;
  private Boolean isCheckoutReady;
  private List<String> checkoutUnreadyReasons;

  /**
   * Find PriceItemDetail by id.
   *
   * @param id id of required item.
   * @return PriceItemDetail having id or null if not found.
   */
  public PriceItemDetail getItemById(String id) {
    return items.stream()
        .filter(priceItemDetail -> priceItemDetail.getItemCorrelationId().equals(id))
        .findFirst()
        .orElse(null);
  }
}
