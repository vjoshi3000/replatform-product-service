package com.tradeprint.product.service.models.contentful;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.tradeprint.product.service.models.PimProduct;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ContentfulAttributeValueDraft implements ContentfulEntryDraft {
  private Fields fields;

  @Data
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  @JsonIgnoreProperties(ignoreUnknown = true)
  public static class Fields {
    private LocalizedValue<String> attributeValueName;

    public Fields(PimProduct.AttributeValue value) {
      String textValue;
      if (value instanceof PimProduct.StringLiteralValue) {
        textValue = ((PimProduct.StringLiteralValue) value).getStringLiteral();
      } else if (value instanceof PimProduct.NumberLiteralValue) {
        textValue = String.valueOf(((PimProduct.NumberLiteralValue) value).getNumberLiteral());
      } else {
        textValue = "";
      }
      this.attributeValueName = new LocalizedValue<>(textValue);
    }
  }

  public ContentfulAttributeValueDraft(PimProduct.AttributeValue value) {
    this.fields = new Fields(value);
  }

  @Override
  public String getEntryType() {
    return "attributeValue";
  }
}
