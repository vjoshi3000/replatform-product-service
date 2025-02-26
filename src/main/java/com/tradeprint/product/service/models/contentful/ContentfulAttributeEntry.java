package com.tradeprint.product.service.models.contentful;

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
public class ContentfulAttributeEntry implements ContentfulEntry {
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

  public String getAttributeName() {
    return getLocalizedField("attributeName", String.class);
  }

  public List<ContentfulContentType> getAttributeValues() {
    return getLocalizedListField("attributeValues", ContentfulContentType.class);
  }
}
