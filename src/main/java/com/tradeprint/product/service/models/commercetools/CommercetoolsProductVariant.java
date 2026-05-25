package com.tradeprint.product.service.models.commercetools;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommercetoolsProductVariant {
  private Integer id;

  private String sku;

  private List<CommercetoolsProductAttribute> attributes;

  private String status;

  private Boolean isMatchingVariant;
}
