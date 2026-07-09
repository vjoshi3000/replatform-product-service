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
@Schema(
    description =
        "Response structure for the price quantity list, keyed by quantity then shipping method.")
public class PriceQuantityListResponse {

  @Schema(description = "Price details keyed by quantity, then by shipping method")
  private Map<String, Map<String, PriceTierDetail>> priceTier;

  @Schema(description = "Fulfillment location identifier", example = "exnn2px6")
  private String fulfillmentLocationId;

  @Schema(description = "Product type identifier", example = "2c2f0974-ee25-4963-9708-2d9b41b87e2f")
  private String productTypeId;

  @Data
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  @JsonIgnoreProperties(ignoreUnknown = true)
  @Schema(description = "Price details for a specific quantity and shipping method.")
  public static class PriceTierDetail {

    @Schema(description = "List price for the tier")
    private Money price;

    @Schema(description = "Discounted price for the tier")
    private Money discountedPrice;

    @Schema(description = "Product level discount applied to the tier")
    private Money productDiscount;

    @Schema(description = "Production time in hours for the tier", example = "72")
    private Integer productionHour;

    @Schema(description = "Buffer time in hours for the tier", example = "24")
    private Integer bufferHour;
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
