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
  private boolean published;

  private CommercetoolsProductData current;

  private CommercetoolsProductData staged;

  private boolean hasStagedChanges;
}
