package com.tradeprint.product.service.models.product.selection;

import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;
import lombok.Data;

@Data
public class ProductSelectorRequest {
  // TODO: Please Ignore this file. This will soon be deprecated as FE will no longer use this
  // Endpoint.

  @NotNull private Map<String, Object> selections;
  private List<String> includeBuckets;
}
