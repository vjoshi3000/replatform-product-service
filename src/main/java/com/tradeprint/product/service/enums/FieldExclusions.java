package com.tradeprint.product.service.enums;

import java.util.Set;
import lombok.Getter;

/**
 * Defines field exclusion sets for Contentful synchronization operations. <br>
 * Used to identify fields that should be excluded during merchandising data copy operations between
 * product versions in Contentful.
 */
@Getter
public enum FieldExclusions {
  PRODUCT(Set.of("productKey", "productName", "productVersion", "attributes")),
  ATTRIBUTE(Set.of("attributeName", "attributeValues")),
  VALUE(Set.of("attributeValueName"));

  private final Set<String> fields;

  FieldExclusions(Set<String> fields) {
    this.fields = fields;
  }
}
