package com.tradeprint.product.service.models.commercetools;

import java.util.List;
import lombok.Data;

@Data
public class CategoryPagedQueryResponse {
  private int limit;
  private int offset;
  private int count;
  private int total;
  private List<Category> results;
}
