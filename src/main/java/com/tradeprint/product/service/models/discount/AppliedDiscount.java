package com.tradeprint.product.service.models.discount;

import com.tradeprint.product.service.models.common.Money;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Represents the Applied Discount. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AppliedDiscount {
  private String type;
  private String id;
  private Money amount;
  private String code;
}
