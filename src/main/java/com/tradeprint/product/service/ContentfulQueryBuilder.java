package com.tradeprint.product.service;

import java.util.HashMap;
import java.util.Map;

public class ContentfulQueryBuilder {
  private final Map<String, Object> params = new HashMap<>();

  // Generic method to add any parameter
  public ContentfulQueryBuilder addParam(String key, Object value) {
    params.put(key, value);
    return this;
  }

  // Helper for content type
  public ContentfulQueryBuilder contentType(String contentType) {
    return addParam("content_type", contentType);
  }

  // Helper for filtering by field (e.g., fields.productKey=abc)
  public ContentfulQueryBuilder filterByField(String fieldName, Object value) {
    return addParam("fields." + fieldName, value);
  }

  // Helper for sorting (e.g., -fields.version)
  public ContentfulQueryBuilder orderBy(String field, boolean descending) {
    String prefix = descending ? "-" : "";
    return addParam("order", prefix + "fields." + field);
  }

  // Helper for limiting results
  public ContentfulQueryBuilder limit(int limit) {
    return addParam("limit", limit);
  }

  public Map<String, Object> build() {
    return new HashMap<>(params); // Return immutable copy
  }
}
