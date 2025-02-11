package com.tradeprint.product.service.models.common;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class GridPrice {
  @Schema(description = "Gross price in cents. Gross = Net + Tax", example = "855300")
  private Long gross;

  @Schema(description = "Net price in cents", example = "712800")
  private Long net;

  @Schema(description = "Tax amount in cents", example = "142500")
  private Long tax;
}
