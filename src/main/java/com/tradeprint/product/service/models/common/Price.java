package com.tradeprint.product.service.models.common;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.tradeprint.product.service.models.interfaces.CorePrice;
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
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Represents price details")
public class Price implements CorePrice {
  @Schema(description = "Taxed price", implementation = Money.class)
  private Money net;

  @Schema(description = "Untaxed price", implementation = Money.class)
  private Money gross;

  @Schema(description = "Discounted taxed price", implementation = Money.class)
  private Money tax;

  public Price(CorePrice price) {
    if (price == null) return;
    if (price.getNet() != null) {
      this.net =
          Money.builder()
              .amount(price.getNet().getAmount())
              .currencyCode(price.getNet().getCurrencyCode())
              .build();
    }
    if (price.getGross() != null) {
      this.gross =
          Money.builder()
              .amount(price.getGross().getAmount())
              .currencyCode(price.getGross().getCurrencyCode())
              .build();
    }
    if (price.getTax() != null) {
      this.tax =
          Money.builder()
              .amount(price.getTax().getAmount())
              .currencyCode(price.getTax().getCurrencyCode())
              .build();
    }
  }
}
