package com.tradeprint.product.service.models.common;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.tradeprint.product.service.models.interfaces.CoreProductSelection;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Data
@Slf4j
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ProductSelection implements CoreProductSelection {
  private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

  @Schema(description = "Name of the product selection", example = "Size")
  @NotBlank(message = "key cannot be blank")
  private String key;

  @Schema(description = "Value of the product selection", example = "Large")
  @NotNull(message = "value cannot be null")
  private Object value;

  public static String getJSONString(List<ProductSelection> selections)
      throws JsonProcessingException {
    try {
      ObjectNode selectionJson = OBJECT_MAPPER.createObjectNode();
      if (selections == null) return null;
      selections.forEach(
          productSelection -> {
            selectionJson.putPOJO(productSelection.getKey(), productSelection.getValue());
          });
      return OBJECT_MAPPER.writeValueAsString(selectionJson);
    } catch (JsonProcessingException jsonProcessingException) {
      log.error(
          "Unable to convert productselections to json: {}", jsonProcessingException.getMessage());
    }
    return null;
  }
}
