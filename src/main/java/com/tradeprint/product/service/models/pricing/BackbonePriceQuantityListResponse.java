package com.tradeprint.product.service.models.pricing;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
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
  private Map<String, PriceTierDetail> priceTier;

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

  @Data
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  @JsonIgnoreProperties(ignoreUnknown = true)
  @Schema(description = "Price details for a specific quantity tier.")
  public static class PriceTierDetail {

    @Schema(description = "List price for the tier")
    private Money price;

    @Schema(description = "Discounted price for the tier")
    private Money discountedPrice;

    @Schema(description = "Product level discount applied to the tier")
    private Money productDiscount;

    @Schema(description = "Production time in hours for the tier", example = "72")
    private Integer productionHour;

    @Schema(description = "Type of price returned for the tier", example = "External")
    private String priceType;

    @Schema(description = "Identifier of the product discount applied, if any")
    private String productDiscountId;

    @Schema(description = "Additional pricing calculation details for the tier")
    private ExtraInfo extraInfo;

    @Schema(description = "E-commerce discount information applied to the tier")
    private List<Object> ecommerceDiscountInfo;
  }

  @Data
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  @JsonIgnoreProperties(ignoreUnknown = true)
  @Schema(description = "Additional pricing calculation details.")
  public static class ExtraInfo {

    @Schema(description = "Named pricing expressions used to derive the final price")
    private Map<String, String> expressions;
  }

  @Data
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  @JsonIgnoreProperties(ignoreUnknown = true)
  @Schema(description = "Monetary amount expressed in the smallest currency unit.")
  public static class Money {

    @Schema(description = "Amount in the smallest currency unit (e.g. pence)", example = "56390")
    private Long centAmount;

    @Schema(description = "ISO currency code", example = "GBP")
    private String currencyCode;
  }
}
