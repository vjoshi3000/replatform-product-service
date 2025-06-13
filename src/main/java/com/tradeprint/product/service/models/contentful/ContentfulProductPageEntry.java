package com.tradeprint.product.service.models.contentful;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.HashMap;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
@NoArgsConstructor
public class ContentfulProductPageEntry implements ContentfulEntry {
  private ContentfulEntrySys sys;
  private Map<String, Object> fields = new HashMap<>();

  @Override
  public ContentfulEntrySys getSys() {
    return sys;
  }

  @Override
  public Map<String, Object> getFields() {
    return fields;
  }
}
