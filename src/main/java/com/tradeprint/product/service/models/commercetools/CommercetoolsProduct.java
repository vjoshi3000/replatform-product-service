package com.tradeprint.product.service.models.commercetools;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CommercetoolsProduct {
  private String id;
  private Long version;
  private String key;
  private String mcpProductName;
  private CommercetoolsProductMasterData masterData;
  private boolean ruleBased;
  private boolean test;
  private String productModelVersion;
  private Map<String, String> categories;
}
