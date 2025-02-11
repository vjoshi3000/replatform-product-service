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
public class CartEvaluationDraft {
  private String country;
  private String postalCode;
  private boolean isPOBox;
  private boolean enablePricing;
  private List<CartEvaluationItem> items;
  private boolean storeTracingRecord;
}
