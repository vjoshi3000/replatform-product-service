package com.tradeprint.product.service.models.commercetools;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommercetoolsReviewRatingStatistics {
  @JsonProperty("averageRating")
  private Double averageRating;

  @JsonProperty("highestRating")
  private Double highestRating;

  @JsonProperty("lowestRating")
  private Double lowestRating;

  @JsonProperty("count")
  private Integer count;

  @JsonProperty("ratingsDistribution")
  private Map<String, Integer> ratingsDistribution;
}
