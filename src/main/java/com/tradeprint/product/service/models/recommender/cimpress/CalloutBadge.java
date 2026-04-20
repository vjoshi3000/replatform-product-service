package com.tradeprint.product.service.models.recommender.cimpress;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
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
public class CalloutBadge {
  private String name;
  private String badgeText;
  private String badgeColorVariant;
  private String badgePromotionStartDate;
  private String badgePromotionEndDate;
}
