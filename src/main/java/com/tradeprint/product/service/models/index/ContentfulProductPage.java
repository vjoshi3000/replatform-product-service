package com.tradeprint.product.service.models.index;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.JsonNode;
import com.tradeprint.product.service.models.contentful.ContentfulProduct;
import com.tradeprint.product.service.models.index.algolia.CalloutBadge;
import com.tradeprint.product.service.models.index.algolia.Seo;
import java.util.List;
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
public class ContentfulProductPage {

  private String displayName;
  private ContentfulProduct product;
  private Seo seo;
  private boolean searchable;
  private SearchableContent searchableContent;

  @Data
  public static class SearchableContent {
    private String path;
    private String searchableAlias;
    private Description searchableDescription;
    private Callout callout;
    private Image searchableImage;
    private Integer searchableQuantityPerMinimumPrice;
    private Integer searchableMinimumPrice;
    private Integer searchableFromUnitPrice;
    private Integer searchableToUnitPrice;
  }

  @Data
  @JsonIgnoreProperties(ignoreUnknown = true)
  public static class Image {

    private String url;
  }

  @Data
  @JsonIgnoreProperties(ignoreUnknown = true)
  public static class Callout {

    private List<CalloutBadge> items;
  }

  @Data
  @JsonIgnoreProperties(ignoreUnknown = true)
  public static class Description {

    private JsonNode json;
  }
}
