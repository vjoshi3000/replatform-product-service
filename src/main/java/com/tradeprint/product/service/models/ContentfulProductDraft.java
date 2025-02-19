package com.tradeprint.product.service.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.tradeprint.product.service.ContentfulEntryDraft;
import java.util.List;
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
  @NoArgsConstructor
  @AllArgsConstructor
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
  }
}
