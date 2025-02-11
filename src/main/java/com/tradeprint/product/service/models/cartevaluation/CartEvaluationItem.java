package com.tradeprint.product.service.models.cartevaluation;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartEvaluationItem {
  private String key;
  private String productConfigurationUrl;
  private Integer deliverableQuantity;
  private Integer productVersion;
}
