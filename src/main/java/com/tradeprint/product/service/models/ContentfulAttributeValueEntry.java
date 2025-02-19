package com.tradeprint.product.service.models;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.HashMap;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Contentful attribute value entry model.
@Data
@NoArgsConstructor // Added to provide no-args constructor
@AllArgsConstructor // Added for completeness
@JsonIgnoreProperties(ignoreUnknown = true)
public class ContentfulAttributeValueEntry implements ContentfulEntry {
  private Fields fields;
  private Sys sys;

  public ContentfulAttributeValueEntry(Product.AttributeValue value) {
    this.fields = new Fields(value);
  }

  @Override
  public String getEntryType() {
    return "attributeValue";
  }

  @Data
  @NoArgsConstructor
  @JsonIgnoreProperties(ignoreUnknown = true)
  public static class Sys {
    private int version;
    private String id;
  }

  @Data
  @NoArgsConstructor
  @JsonIgnoreProperties(ignoreUnknown = true)
  public static class Fields {
    private LocalizedValue<String> attributeValueName;
    // Capture any additional fields at the top level.
    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    private Map<String, Object> additionalProperties = new HashMap<>();

    public Fields(Product.AttributeValue value) {
      String textValue;
      if (value instanceof Product.StringLiteralValue) {
        textValue = ((Product.StringLiteralValue) value).getStringLiteral();
      } else if (value instanceof Product.NumberLiteralValue) {
        textValue = String.valueOf(((Product.NumberLiteralValue) value).getNumberLiteral());
      } else if (value instanceof Product.RangeValue) {
        Product.Range range = ((Product.RangeValue) value).getRange();
        textValue = range.getMinimum() + " - " + range.getMaximum();
      } else {
        textValue = "";
      }
      this.attributeValueName = new LocalizedValue<String>(textValue);
    }

    // Capture any extra fields not explicitly mapped.
    @JsonAnySetter
    public void setAdditionalProperty(String key, Object value) {
      this.additionalProperties.put(key, value);
    }

    // Serialize additional properties at the same level.
    @JsonAnyGetter
    public Map<String, Object> getAdditionalProperties() {
      return additionalProperties;
    }

    // Convert all fields (known + additional) to an ObjectNode.
    public ObjectNode toJsonNode() {
      ObjectMapper mapper = new ObjectMapper();
      return mapper.convertValue(this, ObjectNode.class);
    }
  }
}
