package com.tradeprint.product.service.models.common;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.tradeprint.product.service.models.interfaces.CoreProduct;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Represents a product")
public class Product implements CoreProduct {

  @Schema(description = "Unique identifier for the product", example = "prod123")
  private String id;

  @Schema(description = "List of product selections")
  private List<ProductSelection> selections;

  @Schema(description = "List of variable attributes of the product")
  private List<ProductSelection> variableAttributes;

  @Schema(
      description = "URL for the product configuration",
      example = "http://example.com/product-config")
  private String productConfigUrl;

  @Schema(description = "Stock Keeping Unit code", example = "SKU123")
  private String mcpSku;

  @Schema(description = "MCP version of the product", example = "1")
  private Integer mcpVersion;

  @Schema(description = "Version of the product", example = "1")
  private Integer version;

  @Schema(description = "Name of the product", example = "T-Shirt")
  private String name;

  public Product(CoreProduct product) {
    if (product == null) return;
    this.id = product.getId();
    this.selections = product.getSelections();
    this.variableAttributes = product.getVariableAttributes();
    this.productConfigUrl = product.getProductConfigUrl();
    this.mcpSku = product.getMcpSku();
    this.mcpVersion = product.getMcpVersion();
    this.version = product.getVersion();
    this.name = product.getName();
  }
}
