package com.tradeprint.product.service.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.tradeprint.product.service.ContentfulEntryDraft;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Contentful attribute value entry model.
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ContentfulAttributeValueDraft implements ContentfulEntryDraft {
  private Fields fields;
  private Sys sys;

  public ContentfulAttributeValueDraft(Product.AttributeValue value) {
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

    public Fields(Product.AttributeValue value) {
      String textValue;
      if (value instanceof Product.StringLiteralValue) {
        textValue = ((Product.StringLiteralValue) value).getStringLiteral();
      } else if (value instanceof Product.NumberLiteralValue) {
        textValue = String.valueOf(((Product.NumberLiteralValue) value).getNumberLiteral());
      } else {
        textValue = "";
      }
      this.attributeValueName = new LocalizedValue<String>(textValue);
    }
  }
}
