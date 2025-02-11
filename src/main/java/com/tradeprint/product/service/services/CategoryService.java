package com.tradeprint.product.service.services;

import com.tradeprint.product.service.models.commercetools.Category;

public interface CategoryService {
  Category getCategoryById(String tenantKey, String categoryId);

  Category[] getCategoryWithAncestors(String tenantKey, String categoryId);
}
