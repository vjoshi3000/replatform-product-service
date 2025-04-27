package com.tradeprint.product.service.models.commercetools;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

public class CommercetoolsTaxCategoryReference {
  @JsonProperty("typeId")
  private final String typeId = "tax-category"; // Fixed value per API specs

  @JsonProperty("id")
  private String id;

  @JsonProperty("obj")
  private TaxCategory taxCategory;

  @Data
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class TaxCategory {
    @JsonProperty("id")
    private String id;

    @JsonProperty("version")
    private Long version;

    @JsonProperty("name")
    private String name;

    @JsonProperty("description")
    private String description;

    @JsonProperty("rates")
    private List<TaxRate> rates;

    @JsonProperty("createdAt")
    private String createdAt; // ISO 8601 format

    @JsonProperty("lastModifiedAt")
    private String lastModifiedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TaxRate {
      @JsonProperty("id")
      private String id;

      @JsonProperty("name")
      private String name;

      @JsonProperty("amount")
      private Double amount; // e.g., 0.19 for 19%

      @JsonProperty("includedInPrice")
      private Boolean includedInPrice;

      @JsonProperty("country")
      private String country; // ISO country code

      @JsonProperty("state")
      private String state;

      @JsonProperty("subRates")
      private List<SubRate> subRates;

      @Data
      @Builder
      @NoArgsConstructor
      @AllArgsConstructor
      public static class SubRate {
        @JsonProperty("name")
        private String name;

        @JsonProperty("amount")
        private Double amount;
      }
    }
  }
}
