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
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Contentful product entry model.
@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ContentfulProductDraft implements ContentfulEntryDraft {
  private Fields fields;
  private Sys sys;

  public ContentfulProductDraft(Product product) {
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


    public Fields(Product product) {
      this.productKey = new LocalizedValue<>(product.getProductId());
      this.productName = new LocalizedValue<>(product.getName());
      this.productVersion = new LocalizedValue<>(product.getVersion());
    }

    //    public void setAttributes(List<ContentfulLink> attributes) {
    //      this.attributes = new LocalizedValue<>(attributes);
    //    }

  }
}
