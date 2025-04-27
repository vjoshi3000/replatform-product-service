package com.tradeprint.product.service.models.commercetools;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommercetoolsMoney {
  @JsonProperty("currencyCode")
  private String currencyCode;

  @JsonProperty("centAmount")
  private Long centAmount;

  @JsonProperty("type")
  private String type;
}
