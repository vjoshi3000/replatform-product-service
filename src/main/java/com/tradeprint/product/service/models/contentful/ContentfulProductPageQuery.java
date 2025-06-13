package com.tradeprint.product.service.models.contentful;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class ContentfulProductPageQuery {
  private int total;
  private int skip;
  private int limit;
  private List<ContentfulProductPageEntry> items;
}
