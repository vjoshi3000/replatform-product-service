package com.tradeprint.product.service.models;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public abstract class ContentfulEntry {
  protected Sys sys;
  protected Map<String, Object> fields = new HashMap<>();

  @JsonAnySetter
  public void addField(String key, Object value) {
    this.fields.put(key, value);
  }

  @JsonAnyGetter
  public Map<String, Object> getFields() {
    return this.fields;
  }

  // A shared ObjectMapper instance (avoid recreating it on every call)
  private static final ObjectMapper MAPPER = new ObjectMapper();

  /**
   * Extracts a localized value from the given field (assuming the structure is a Map with key "en-GB").
   *
   * @param fieldName the name of the field in the JSON.
   * @param clazz     the desired return type.
   * @param <T>       the type parameter.
   * @return the localized value converted to the specified type, or null if not available.
   */
  protected <T> T getLocalizedField(String fieldName, Class<T> clazz) {
    Object field = fields.get(fieldName);
    if (field instanceof Map) {
      Object localized = ((Map<?, ?>) field).get("en-GB");
      if (localized != null) {
        return MAPPER.convertValue(localized, clazz);
      }
    }
    return null;
  }

  /**
   * Extracts a list from a localized field.
   *
   * @param fieldName the name of the field in the JSON.
   * @param clazz     the class of the list elements.
   * @param <T>       the type parameter.
   * @return a list of localized values converted to the specified type (empty if not present).
   */
  protected <T> List<T> getLocalizedListField(String fieldName, Class<T> clazz) {
    Object field = fields.get(fieldName);
    if (field instanceof Map) {
      Object listValue = ((Map<?, ?>) field).get("en-GB");
      if (listValue instanceof List) {
        return ((List<?>) listValue).stream()
                .map(item -> MAPPER.convertValue(item, clazz))
                .collect(Collectors.toList());
      }
    }
    return Collections.emptyList();
  }

  @Data
  @JsonIgnoreProperties(ignoreUnknown = true)
  public static class Sys {
    private String id;
    private Integer version;
    private ContentfulLink contentType;
  }
}