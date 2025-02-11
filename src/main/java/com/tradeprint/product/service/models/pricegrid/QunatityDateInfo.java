package com.tradeprint.product.service.models.pricegrid;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class QunatityDateInfo {
  private Integer quantity;
  private String shippingDate;
}
