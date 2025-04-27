package com.tradeprint.product.service.models.commercetools;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.ZonedDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CommercetoolsProduct {
  @JsonProperty("id")
  private String id;

  @JsonProperty("version")
  private Long version;

  @JsonProperty("key")
  private String key;

  @JsonProperty("productType")
  private CommercetoolsProductTypeReference productType;

  @JsonProperty("masterData")
  private CommercetoolsProductCatalogData masterData;

  @JsonProperty("taxCategory")
  private CommercetoolsTaxCategoryReference taxCategory;

  @JsonProperty("stateReference")
  private CommercetoolsStateReference state;

  @JsonProperty("reviewRatingStatistics")
  private CommercetoolsReviewRatingStatistics reviewRatingStatistics;

  @JsonProperty("priceMode")
  private ProductPriceModeEnum priceMode;

  @JsonProperty("ruleBased")
  private String ruleBased;

  @JsonProperty("createdAt")
  private ZonedDateTime createdAt;

  @JsonProperty("lastModifiedAt")
  private ZonedDateTime lastModifiedAt;

  public enum ProductPriceModeEnum {
    @JsonProperty("Embedded")
    EMBEDDED,
    @JsonProperty("Standalone")
    STANDALONE
  }
}
