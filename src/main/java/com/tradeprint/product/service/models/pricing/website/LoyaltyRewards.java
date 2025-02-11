package com.tradeprint.product.service.models.pricing.website;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Represents Loyalty rewards */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class LoyaltyRewards {
  private String id;
  private String type;
  private List<Discount> discounts;
  private int priorityLevel;

  // Inner Class for Discount
  @Data
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class Discount {
    private String id;
    private String discountType;
    private Value value;
    private List<String> targets;
    private List<String> excludedItemCorrelationIds;
    private List<String> includedItemCorrelationIds;

    // Inner Class for Value
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Value {
      private Long amount;
      private Integer fractionDigits;
      private Boolean includesTax;
    }
  }
}
