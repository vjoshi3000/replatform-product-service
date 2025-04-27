package com.tradeprint.product.service.models.contentful;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.tradeprint.product.service.models.PimProduct;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ContentfulAttributeDraft implements ContentfulEntryDraft {
  private Fields fields;

  @Data
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  @JsonIgnoreProperties(ignoreUnknown = true)
  public static class Fields {
    private LocalizedValue<String> attributeName;
    private LocalizedValue<List<ContentfulContentType>> attributeValues;

    public Fields(PimProduct.Attribute attribute) {
      this.attributeName = new LocalizedValue<>(attribute.getKey());
    }
  }

  public ContentfulAttributeDraft(PimProduct.Attribute attribute) {
    this.fields = new Fields(attribute);
  }

  @Override
  public String getEntryType() {
    return "attribute";
  }
}
