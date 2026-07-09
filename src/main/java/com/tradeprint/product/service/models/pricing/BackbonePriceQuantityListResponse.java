package com.tradeprint.product.service.models.pricing;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "Response structure for the price quantity list, keyed by quantity.")
public class BackbonePriceQuantityListResponse {

  @Schema(description = "Type of price returned", example = "External")
  private String priceType;

  @Schema(description = "Price details keyed by quantity")
  private Map<String, QuantityPriceTierDetail> priceTier;

  @Schema(description = "Fulfiller location identifier", example = "exnn2px6")
  private String fulfillerLocation;

  @Schema(description = "Product type identifier", example = "2c2f0974-ee25-4963-9708-2d9b41b87e2f")
  private String productTypeId;

  @Schema(description = "MCP SKU associated with the product")
  private String mcpSku;

  @Schema(description = "Product key")
  private String productKey;

  @Schema(description = "Quantity the price tiers were pivoted on")
  private String pivotedOn;

  @Schema(description = "Unit type for production hours", example = "HH")
  private String productionHourType;
}
