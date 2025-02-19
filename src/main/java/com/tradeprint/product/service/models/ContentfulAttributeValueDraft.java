package com.tradeprint.product.service.models;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.tradeprint.product.service.ContentfulEntryDraft;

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
      } else if (value instanceof Product.RangeValue) {
        Product.Range range = ((Product.RangeValue) value).getRange();
        textValue = range.getMinimum() + " - " + range.getMaximum();
      } else {
        textValue = "";
      }
      this.attributeValueName = new LocalizedValue<String>(textValue);
    }


  }
}
