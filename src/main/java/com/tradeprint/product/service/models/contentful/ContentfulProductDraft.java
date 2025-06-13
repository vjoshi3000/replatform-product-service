package com.tradeprint.product.service.models.contentful;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.tradeprint.product.service.models.PimProduct;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// Contentful product entry model.
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ContentfulProductDraft implements ContentfulEntryDraft {

  private Fields fields;

  @Data
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  @JsonIgnoreProperties(ignoreUnknown = true)
  public static class Fields {
    private LocalizedValue<String> productKey;
    private LocalizedValue<String> productName;
    private LocalizedValue<String> productVersion;
    private LocalizedValue<String> variantKey;
    private LocalizedValue<String> variantId;
    private LocalizedValue<List<ContentfulContentType>> attributes;

    public Fields(PimProduct product) {
      this.productKey = new LocalizedValue<>(product.getProductId());
      this.productName = new LocalizedValue<>(product.getName());
      this.productVersion = new LocalizedValue<>(product.getVersion());
    }
  }

  public ContentfulProductDraft(PimProduct product) {
    this.fields = new Fields(product);
  }

  @Override
  public String getEntryType() {
    return "product";
  }
}
