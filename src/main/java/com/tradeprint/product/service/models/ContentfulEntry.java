package com.tradeprint.product.service.models;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

// ContentfulEntry.java

public interface ContentfulEntry {

  ObjectMapper mapper = new ObjectMapper();

  ContentfulEntrySys getSys();

  Map<String, Object> getFields();

  /**
   * Retrieves the entry ID from system metadata.
   */
  default String getId() {
    return Optional.ofNullable(getSys()).map(ContentfulEntrySys::getId).orElse(null);
  }

  /**
   * Retrieves the version from system metadata.
   */
  default Integer getVersion() {
    return Optional.ofNullable(getSys()).map(ContentfulEntrySys::getVersion).orElse(null);
  }

  /**
   * Retrieves the content type ID from system metadata.
   */
  default String getContentTypeId() {
    return Optional.ofNullable(getSys())
            .map(ContentfulEntrySys::getContentType)
            .map(ContentfulLink::getSys)
            .map(ContentfulLink.Sys::getId)
            .orElse(null);
  }

  default <T> T getLocalizedField(String fieldName, Class<T> clazz) {
    Object field = getFields().get(fieldName);
    if (field instanceof Map) {
      Object localized = ((Map<?, ?>) field).get("en-GB");
      return mapper.convertValue(localized, clazz);
    }
    return null;
  }

  default <T> List<T> getLocalizedListField(String fieldName, Class<T> clazz) {
    Object field = getFields().get(fieldName);
    if (field instanceof Map) {
      Object listValue = ((Map<?, ?>) field).get("en-GB");
      if (listValue instanceof List) {
        return ((List<?>) listValue)
            .stream().map(item -> mapper.convertValue(item, clazz)).collect(Collectors.toList());
      }
    }
    return Collections.emptyList();
  }
}
