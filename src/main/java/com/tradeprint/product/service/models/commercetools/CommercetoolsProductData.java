package com.tradeprint.product.service.models.commercetools;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommercetoolsProductData {
  private Map<String, String> name;

  private Map<String, String> description;

  private CommercetoolsProductVariant masterVariant;

  private List<CommercetoolsProductVariant> variants;

  private List<Category> categories;

  public List<CommercetoolsProductVariant> getAllVariants() {
    List<CommercetoolsProductVariant> nonMaster = getVariants();
    List<CommercetoolsProductVariant> allVariants = new ArrayList<>(1 + nonMaster.size());
    allVariants.add(getMasterVariant());
    allVariants.addAll(nonMaster);
    return allVariants;
  }

  @Data
  public static class Category {
    private String typeId;
    private String id;
  }
}
