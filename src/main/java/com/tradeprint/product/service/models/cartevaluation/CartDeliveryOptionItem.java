package com.tradeprint.product.service.models.cartevaluation;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartDeliveryOptionItem {
  public String key;
  public List<String> dates;
  public String expiryDate;
  public Boolean fallback;
}
