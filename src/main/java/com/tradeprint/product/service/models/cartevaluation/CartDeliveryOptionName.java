package com.tradeprint.product.service.models.cartevaluation;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartDeliveryOptionName {
  public String locale;
  public String name;
  public String description;
}
