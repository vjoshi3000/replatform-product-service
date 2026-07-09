package com.tradeprint.product.service.models.pricing;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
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
@Schema(description = "Price details for a specific quantity tier.")
public class QuantityPriceTierDetail {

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
