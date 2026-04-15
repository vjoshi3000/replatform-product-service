package com.tradeprint.product.service.models.contentful;

import java.util.List;
import java.util.stream.Collectors;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Data
public class ContentfulProduct {
  // Main product info
  private String productName;
  private String productKey;

  private String variantKey;
  private String productVersion;

  private String variantId;

  private Integer popularityIndex;

  private List<ProductAttribute> attributes;

  @Getter
  @Setter
  public static class ProductAttribute {
    private String attributeName;
    private String attributeAlias;
    private String attributeId;
    private List<ProductAttributeValue> attributeValues;
    private List<AttributeGroup> attributeGroups;

    public List<String> getAttributeValueNames() {
      if (attributeValues == null) {
        return List.of();
      }
      return attributeValues.stream()
          .map(ProductAttributeValue::getAttributeValueName)
          .collect(Collectors.toList());
    }
  }

  @Getter
  @Setter
  public static class AttributeGroup {
    private String attributeAudienceId;
    private String audienceName;
  }

  @Getter
  @Setter
  public static class ProductAttributeValue {
    private String attributeValueName;
    private String attributeValueAlias;
    private String attributeValueId;
  }
}
