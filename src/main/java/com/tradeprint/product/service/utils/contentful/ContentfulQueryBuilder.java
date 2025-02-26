package com.tradeprint.product.service.utils.contentful;

import java.util.HashMap;
import java.util.Map;

/**
 * Builder utility for constructing Contentful API query parameters.
 *
 * <p>Provides a fluent interface for building complex Contentful queries with type-safe methods for
 * common parameters. Supports content type filtering, field filtering, sorting, and result
 * limiting.
 *
 * <h3>Example Usage:</h3>
 *
 * <pre>
 * Map<String, Object> query = new ContentfulQueryBuilder()
 *     .contentType("product")
 *     .filterByField("productKey", "ABC123")
 *     .orderBy("productVersion", true)
 *     .limit(5)
 *     .build();
 * </pre>
 */
public class ContentfulQueryBuilder {
  private final Map<String, Object> params = new HashMap<>();

  /**
   * Adds a generic query parameter
   *
   * @param key Parameter name (e.g., "include", "skip")
   * @param value Parameter value
   * @return Current builder instance for chaining
   */
  public ContentfulQueryBuilder addParam(String key, Object value) {
    params.put(key, value);
    return this;
  }

  /**
   * Filters results by content type
   *
   * @param contentType The ID of the content type to query (e.g., "product")
   * @return Current builder instance
   */
  public ContentfulQueryBuilder contentType(String contentType) {
    return addParam("content_type", contentType);
  }

  /**
   * Adds equality filter for a specific field
   *
   * @param fieldName Name of the field to filter on (without "fields." prefix)
   * @param value Value to match exactly
   * @return Current builder instance
   */
  public ContentfulQueryBuilder filterByField(String fieldName, Object value) {
    return addParam("fields." + fieldName, value);
  }

  /**
   * Configures result sorting order
   *
   * @param field Field name to sort by (without "fields." prefix)
   * @param descending True for descending order, false for ascending
   * @return Current builder instance
   */
  public ContentfulQueryBuilder orderBy(String field, boolean descending) {
    String prefix = descending ? "-" : "";
    return addParam("order", prefix + "fields." + field);
  }

  /**
   * Limits the number of returned entries
   *
   * @param limit Maximum results to return (1-1000)
   * @return Current builder instance
   */
  public ContentfulQueryBuilder limit(int limit) {
    return addParam("limit", limit);
  }

  /**
   * Finalizes and returns the built query parameters
   *
   * @return Immutable map of query parameters ready for API requests
   */
  public Map<String, Object> build() {
    return new HashMap<>(params);
  }
}
