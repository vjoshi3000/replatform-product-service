package com.tradeprint.product.service.models;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.HashMap;
import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
@NoArgsConstructor
public class AttributeValueEntry implements ContentfulEntry {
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

  public String getAttributeValueName() {
    return getLocalizedField("attributeValueName", String.class);
  }
}
