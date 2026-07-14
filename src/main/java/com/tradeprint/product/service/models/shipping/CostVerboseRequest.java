package com.tradeprint.product.service.models.shipping;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CostVerboseRequest {
  private String productId;
  private Integer quantity;
  private Boolean staged;
  private String mcpSku;
  private List<VariableAttribute> variableAttributes;
  private List<String> verboseAttributes;
}
