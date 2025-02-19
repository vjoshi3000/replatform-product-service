package com.tradeprint.product.service.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class ContentfulQueryResponse {
  private int total;
  private int skip;
  private int limit;
  private List<ProductEntry> items;
}
