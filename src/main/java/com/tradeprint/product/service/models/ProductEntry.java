package com.tradeprint.product.service.models;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
@NoArgsConstructor
public class ProductEntry implements ContentfulEntry {
  private ContentfulEntrySys sys;
  private Map<String, Object> fields = new HashMap<>();

  @JsonAnySetter
  public void addField(String key, Object value) {
    fields.put(key, value);
  }

  @Override
  public Map<String, Object> getFields() {
    return fields;
  }

  // Product-specific methods
  public String getProductKey() {
    return getLocalizedField("productKey", String.class);
  }

  public Integer getProductVersion() {
    return getLocalizedField("productVersion", Integer.class);
  }

  public List<ContentfulLink> getAttributes() {
    return getLocalizedListField("attributes", ContentfulLink.class);
  }
}
