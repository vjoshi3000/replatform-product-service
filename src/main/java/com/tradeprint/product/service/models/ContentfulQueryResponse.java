package com.tradeprint.product.service.models;

import java.util.List;
import lombok.Data;

@Data
public class ContentfulQueryResponse {
  private int total;
  private int skip;
  private int limit;
  private List<ContentfulEntryResponse> items;
}
