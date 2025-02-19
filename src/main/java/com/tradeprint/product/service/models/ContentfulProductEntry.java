package com.tradeprint.product.service.models;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Contentful product entry model.
@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ContentfulProductEntry implements ContentfulEntry {
  private Fields fields;
  private Sys sys;

  public ContentfulProductEntry(Product product) {
    this.fields = new Fields(product);
  }

  @Override
  public String getEntryType() {
    return "product";
  }

  @Data
  @JsonIgnoreProperties(ignoreUnknown = true)
  public static class Sys {
    private int version;
    private String id;
  }

  @Data
  @NoArgsConstructor // Added to provide no-args constructor
  @AllArgsConstructor // Added for completeness
  @JsonIgnoreProperties(ignoreUnknown = true)
  public static class Fields {
    private LocalizedValue<String> productKey;
    private LocalizedValue<String> productName;
    private LocalizedValue<String> productVersion;
    private LocalizedValue<List<ContentfulLink>> attributes;

    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    private Map<String, Object> additionalProperties = new HashMap<>();

    public Fields(Product product) {
      this.productKey = new LocalizedValue<>(product.getProductId());
      this.productName = new LocalizedValue<>(product.getName());
      this.productVersion = new LocalizedValue<>(product.getVersion());
    }

    //    public void setAttributes(List<ContentfulLink> attributes) {
    //      this.attributes = new LocalizedValue<>(attributes);
    //    }

    // Use @JsonAnySetter to capture any fields not mapped above
    @JsonAnySetter
    public void setAdditionalProperty(String key, Object value) {
      this.additionalProperties.put(key, value);
    }

    // Use @JsonAnyGetter so that during serialization these properties are merged at the top level.
    @JsonAnyGetter
    public Map<String, Object> getAdditionalProperties() {
      return this.additionalProperties;
    }

    // Converts all properties (known + additional) to an ObjectNode.
    public ObjectNode toJsonNode() {
      ObjectMapper mapper = new ObjectMapper();
      return mapper.convertValue(this, ObjectNode.class);
    }
  }
}
