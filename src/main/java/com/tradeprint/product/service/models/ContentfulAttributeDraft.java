package com.tradeprint.product.service.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.tradeprint.product.service.ContentfulEntryDraft;
import java.util.List;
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
    private LocalizedValue<List<ContentfulLink>> attributeValues;

    public Fields(Product.Attribute attribute) {
      this.attributeName = new LocalizedValue<>(attribute.getKey());
    }
  }
}
