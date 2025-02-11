package com.tradeprint.product.service.models.common.draft;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.tradeprint.product.service.models.common.Price;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "Represents price details draft")
public class PriceDraft {
  @Schema(
      description = "Gross price of the item with tax",
      example = "1000",
      requiredMode = Schema.RequiredMode.REQUIRED)
  @NotNull(message = "grossAmount value should not be null")
  @PositiveOrZero(message = "gross amount cannot be zero or negative")
  private Long grossAmount;

  @Schema(
      description = "Net price of the item without tax",
      example = "900",
      requiredMode = Schema.RequiredMode.REQUIRED)
  @NotNull(message = "netAmount value should not be null")
  @PositiveOrZero(message = "net amount cannot be zero or negative")
  private Long netAmount;

  public PriceDraft(Price price) {
    if (price != null) {
      if (price.getGross() != null) {
        this.grossAmount = price.getGross().getAmount();
      }
      if (price.getNet() != null) {
        this.netAmount = price.getNet().getAmount();
      }
    }
  }
}
