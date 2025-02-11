package com.tradeprint.product.service.models.pricing;

import com.tradeprint.product.service.models.common.Price;
import com.tradeprint.product.service.models.discount.AppliedDiscount;
import java.util.List;
import lombok.Builder;
import lombok.Data;

/** Contains pricing details for the shipping. */
@Data
@Builder
public class ShippingItemDetail {
  private Price price;
  private Price listPrice;
  private String taxRate;
  private String discountId;
  private String deliveryOptionId;
  private List<AppliedDiscount> appliedDiscounts;
}
