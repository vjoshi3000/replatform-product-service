package com.tradeprint.product.service.models;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.tradeprint.product.service.ContentfulEntryDraft;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ContentfulAttributeDraft implements ContentfulEntryDraft {
  private Fields fields;
  private Sys sys;

  public ContentfulAttributeDraft(Product.Attribute attribute) {
    this.fields = new Fields(attribute);
  }

  @Override
  public String getEntryType() {
    return "attribute";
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
    private LocalizedValue<String> attributeName;
    // The attributeValues field is a list of links (wrapped in a localized value)
    private LocalizedValue<List<ContentfulLink>> attributeValues;
    // Capture any additional fields at the same level.


    public Fields(Product.Attribute attribute) {
      this.attributeName = new LocalizedValue<>(attribute.getKey());
    }

    //    public void setAttributeValues(List<ContentfulLink> attributeValues) {
    //      this.attributeValues = new LocalizedValue<>(attributeValues);
    //    }

    // Jackson will call this for any properties not mapped to a field.


    // Converts the entire fields object (known + additional) into an ObjectNode.

  }
}
