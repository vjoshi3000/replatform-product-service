package com.tradeprint.product.service.models.index.algolia;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.tradeprint.product.service.models.CalloutBadge;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class AlgoliaProductRecord {

  private String objectID;
  private String path;
  private String imageLink;
  private String description;
  private JsonNode descriptionJson;
  private List<String> categories;
  private List<Map<String, List<String>>> attributes;
  private CalloutBadge calloutBadge;
  private String productKey;
  private String alias;
  private String displayName;
  private Integer minimumPrice;
  private Integer fromUnitPrice;
  private Integer toUnitPrice;
  private Integer quantityPerMinimumPrice;
  private String formattedPriceBundle;
  private String formattedUnitCost;
  private Integer popularity;
}
