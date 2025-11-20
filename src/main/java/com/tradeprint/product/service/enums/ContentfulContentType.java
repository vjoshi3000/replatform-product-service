package com.tradeprint.product.service.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum ContentfulContentType {
  PRODUCT_PAGE("productPage"),
  SEARCHABLE_CONTENT("searchableContent"),
  PRODUCT("product"),
  ATTRIBUTE("attribute"),
  ATTRIBUTE_VALUE("attributeValue"),
  SEO("seo");

  private final String value;

  ContentfulContentType(String value) {
    this.value = value;
  }

  @JsonValue
  public String getValue() {
    return value;
  }

  @JsonCreator
  public static ContentfulContentType fromValue(String value) {
    for (ContentfulContentType t : values()) {
      if (t.value.equalsIgnoreCase(value)) {
        return t;
      }
    }
    throw new IllegalArgumentException("Invalid ContentfulContentType: " + value);
  }
}
