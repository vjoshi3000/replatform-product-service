package com.tradeprint.product.service.services.impl;

import com.tradeprint.product.service.clients.retrofit.CommercetoolsClient;
import com.tradeprint.product.service.exceptions.BusinessException;
import com.tradeprint.product.service.exceptions.ErrorCode;
import com.tradeprint.product.service.models.commercetools.Category;
import com.tradeprint.product.service.models.commercetools.CategoryPagedQueryResponse;
import com.tradeprint.product.service.models.commercetools.CategoryReference;
import com.tradeprint.product.service.services.CategoryService;
import java.util.*;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import retrofit2.Response;

@Service
@Slf4j
@RequiredArgsConstructor
public class CommercetoolsCategoryService implements CategoryService {

  private final CommercetoolsClient commercetoolsClient;

  @Override
  @SneakyThrows
  public Category getCategoryById(String tenant, String categoryId) {
    Response<Category> response = commercetoolsClient.getCategory(tenant, categoryId).execute();

    if (response.isSuccessful() && Objects.nonNull(response.body())) {
      return response.body();
    } else {
      log.error(
          "Error fetching entry from Category from commercetools by categoryId: {}. Response code: {}",
          categoryId,
          response.code());
      throw new BusinessException(
          ErrorCode.NOT_FOUND, "no category found for category id: " + categoryId);
    }
  }

  @Override
  @SneakyThrows
  public Category[] getCategoryWithAncestors(String tenant, String categoryId) {

    Response<Category> response = commercetoolsClient.getCategory(tenant, categoryId).execute();
    if (response.isSuccessful() && Objects.nonNull(response.body())) {
      Category category = response.body();
      if (!CollectionUtils.isEmpty(category.getAncestors())) {
        int size = category.getAncestors().size() + 1;
        int i = 0;
        Category[] categoriesWithAncestors = new Category[size];
        categoriesWithAncestors[size - 1] = category; // push this category at last index
        String where =
            "id in (\""
                + category.getAncestors().stream()
                    .map(CategoryReference::getId)
                    .collect(Collectors.joining("\", \""))
                + "\")";
        Response<CategoryPagedQueryResponse> queryResponse =
            commercetoolsClient.queryCategories(tenant, where).execute();
        if (queryResponse.isSuccessful()
            && Objects.nonNull(queryResponse.body())
            && queryResponse.body().getCount() > 0) {
          List<Category> ancestors = queryResponse.body().getResults();
          // sort ancestors by length
          ancestors.sort(
              Comparator.comparing(
                  c -> {
                    return c.getAncestors().size();
                  }));
          for (Category cat : ancestors) {
            categoriesWithAncestors[i++] = cat;
          }
        }
        return categoriesWithAncestors;
      } else {
        return new Category[] {category};
      }
    } else {
      log.error(
          "Error fetching entry from Category from commercetools by categoryId: {}. Response code: {}",
          categoryId,
          response.code());
      throw new BusinessException(
          ErrorCode.NOT_FOUND, "no category found for category id: " + categoryId);
    }
  }
}
