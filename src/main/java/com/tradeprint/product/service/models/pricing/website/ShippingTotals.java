package com.tradeprint.product.service.models.pricing.website;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents the total shipping costs and related information for a specific delivery group.
 *
 * <p>This class holds the details about the shipping totals, including the correlation ID for the
 * delivery group, the delivery option ID used in eCommerce, and the total price fields associated
 * with the shipping.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ShippingTotals {
  private String deliveryGroupCorrelationId;
  private PriceFields total;
}
