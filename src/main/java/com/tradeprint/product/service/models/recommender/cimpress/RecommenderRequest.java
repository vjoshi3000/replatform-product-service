package com.tradeprint.product.service.models.recommender.cimpress;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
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
  private String item_id;
  private String locale;
  private String category_id;

  @Data
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  @JsonIgnoreProperties(ignoreUnknown = true)
  public static class CalloutBadge {
    private String name;
    private String badgeText;
    private String badgeColorVariant;
    private String badgePromotionStartDate;
    private String badgePromotionEndDate;
  }
}
