package com.tradeprint.product.service.models.common;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.tradeprint.product.service.models.interfaces.CoreMoney;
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
@Schema(description = "Represents monetary value with currency information")
public class Money implements CoreMoney {

  @Schema(description = "Amount", example = "100")
  private Long amount;

  @Schema(description = "Currency code in ISO 4217 format", example = "USD")
  private String currencyCode;
}
