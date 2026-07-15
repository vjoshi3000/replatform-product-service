package com.tradeprint.product.service.services.shipping;

import com.tradeprint.product.service.models.shipping.CostVerboseRequest;
import com.tradeprint.product.service.models.shipping.VariableAttribute;
import java.util.List;
import java.util.stream.Collectors;
import org.apache.commons.lang3.StringUtils;

public class CostVerboseRequestBuilder {

  public static CostVerboseRequest buildCostVerboseRequest(
      String productId,
      Integer quantity,
      String mcpSku,
      List<VariableAttribute> variableAttributes,
      List<String> verboseAttributes) {
    return CostVerboseRequest.builder()
        .productId(productId)
        .quantity(quantity)
        .staged(false)
        .mcpSku(mcpSku)
        .variableAttributes(
            variableAttributes.stream()
                .map(CostVerboseRequestBuilder::buildVariableAttribute)
                .collect(Collectors.toList()))
        .verboseAttributes(verboseAttributes)
        .build();
  }

  private static VariableAttribute buildVariableAttribute(VariableAttribute attribute) {
    return VariableAttribute.builder()
        .name(stripUnderscoresAndSuffix(attribute.getName()))
        .value(attribute.getValue())
        .build();
  }

  private static String stripUnderscoresAndSuffix(String str) {
    String result = str;
    if (StringUtils.isNotEmpty(result)) {
      result = result.replaceAll("___LOV", "").replaceAll("___LOR", "").replaceAll("_", " ");
    }
    return result;
  }
}
