package com.tradeprint.product.service.models.pricing;

import com.tradeprint.product.service.models.common.Address.Address;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Generic pricing request to fetch item prices from pricing service. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PricingDraft {
  private String couponCode;
  private Address shippingAddress;
  private Address billingAddress;
  private String shopperId;
  private List<PriceItemDraft> items;
  private Long loyaltyRewardAmount;
}
