package com.tradeprint.product.service.models.shipping;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecalculateArrivalDateResponse {
  private String date;
  private String timeToLive;
  private String productionStartDate;

  @JsonProperty("seconds_IN_A_DAY")
  private Integer secondsInADay;
}
