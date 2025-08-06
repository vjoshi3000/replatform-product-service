package com.tradeprint.product.service.models.commercetools;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommercetoolsProductMasterData {
  private Boolean published;

  private CommercetoolsProductData current;

  private CommercetoolsProductData staged;

  private Boolean hasStagedChanges;
}
