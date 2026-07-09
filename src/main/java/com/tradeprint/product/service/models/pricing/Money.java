package com.tradeprint.product.service.models.pricing;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "Monetary amount expressed in the smallest currency unit.")
public class Money {

  @Schema(description = "Amount in the smallest currency unit (e.g. pence)", example = "56390")
  private Long centAmount;

  @Schema(description = "ISO currency code", example = "GBP")
  private String currencyCode;
}
