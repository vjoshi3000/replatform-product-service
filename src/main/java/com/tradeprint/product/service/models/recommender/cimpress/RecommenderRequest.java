package com.tradeprint.product.service.models.recommender.cimpress;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.tradeprint.product.service.models.CalloutBadge;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RecommenderRequest {
  private CalloutBadge calloutBadge;
  private String action;

  @JsonProperty("item_id")
  private String itemId;

  private String locale;

  @JsonProperty("category_id")
  private String categoryId;
}
