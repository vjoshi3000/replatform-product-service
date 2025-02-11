package com.tradeprint.product.service.models.pricing;

import com.tradeprint.product.service.models.common.Price;
import com.tradeprint.product.service.models.discount.AppliedDiscount;
import java.util.List;
import lombok.Builder;
import lombok.Data;

/** Provides complete item pricing with shipping and applied discount. */
@Data
@Builder
public class PriceItemDetail {
  private String itemCorrelationId;
  private Price price;
  private Price listPrice;
  private ShippingItemDetail shipping;
  private String taxRate;
  private String discountId; // this field needs to be removed
  private List<AppliedDiscount> appliedDiscounts;
}
