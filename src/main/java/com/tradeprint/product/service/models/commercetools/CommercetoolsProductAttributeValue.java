package com.tradeprint.product.service.models.commercetools;

import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommercetoolsProductAttributeValue {

  private String key;
  private Map<String, String> label;
  private String typeId;
  private String id;
}
