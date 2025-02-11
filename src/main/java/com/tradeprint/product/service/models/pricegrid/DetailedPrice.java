package com.tradeprint.product.service.models.pricegrid;

import com.tradeprint.product.service.models.common.GridPrice;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@Schema(
    description = "Details of the price, including unit price, list price, and discounted price.")
public class DetailedPrice {

  @Schema(description = "Unit price in cents", example = "1426")
  private Long unitPrice;

  @Schema(description = "List price in cents, without any discounts applied.")
  private GridPrice listPrice;

  @Schema(description = "Discounted price in cents, showing the final price after any discounts.")
  private GridPrice discountedPrice;
}
