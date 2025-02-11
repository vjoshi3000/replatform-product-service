package com.tradeprint.product.service.models.commercetools;

import java.util.List;
import java.util.Map;
import lombok.Data;
import org.springframework.util.CollectionUtils;

@Data
public class Category {
  private String id;
  private int version;
  private int lastMessageSequenceNumber;
  private String createdAt;
  private String lastModifiedAt;
  private Map<String, String> name;
  private Map<String, String> slug;
  private Map<String, String> description;
  private List<CategoryReference> ancestors;
  private CategoryReference parent;
  private String orderHint;
  private List<Object> assets;

  public String getLocaleName(String locale) {
    if (!CollectionUtils.isEmpty(this.getName()) && this.getName().containsKey(locale)) {
      return this.getName().get(locale);
    }
    return null;
  }
}
