package com.tradeprint.product.service.models.index.algolia;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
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
  private List<String> categories;
  private Map<String, String> attributes;
  private CalloutBadge calloutBadge;
  private String productKey;
  private String displayName;
}
