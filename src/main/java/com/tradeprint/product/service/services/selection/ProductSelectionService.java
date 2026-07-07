package com.tradeprint.product.service.services.selection;

import static com.tradeprint.product.service.constant.CommonConstant.FULLY_RESOLVED;
import static com.tradeprint.product.service.constant.CommonConstant.UNRESOLVED;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.tradeprint.product.service.clients.retrofit.ProductSelectorApiClient;
import com.tradeprint.product.service.models.commercetools.Category;
import com.tradeprint.product.service.models.product.selection.ProductSelectorRequest;
import com.tradeprint.product.service.models.product.selection.ProductSelectorResponse;
import com.tradeprint.product.service.models.product.selection.ProductSelectorResponse.Attribute;
import com.tradeprint.product.service.services.BackboneService;
import com.tradeprint.product.service.services.CategoryService;
import java.io.IOException;
import java.util.Iterator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import retrofit2.Response;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProductSelectionService {

  // TODO: Please Ignore this file. This will soon be deprecated as FE will no longer use this
  // Endpoint.

  private final ProductSelectorApiClient productSelectorApiClient;
  private final BackboneService backboneService;
  private final CategoryService categoryService;

  public ProductSelectorResponse validateProductSelection(
      String productKey, String productVersion, ProductSelectorRequest request) {
    try {
      // Ensure the request has necessary buckets
      request.setIncludeBuckets(List.of("option"));

      Response<ProductSelectorResponse> response =
          productSelectorApiClient
              .validateProductSelection(productKey, productVersion, request)
              .execute();
      ProductSelectorResponse productSelectorResponse = response.body();
      String state = productSelectorResponse.getState();
      if (!FULLY_RESOLVED.equalsIgnoreCase(state)) {

        List<Attribute> attributes = productSelectorResponse.getAttributes();

        Iterator<Attribute> iterator = attributes.iterator();
        while (iterator.hasNext()) {
          Attribute attribute = iterator.next();
          // Check if resolutionStrategy is present
          if (attribute.getResolutionStrategy() != null) {
            iterator.remove();
          } else {
            attribute.setResolutionStrategy(UNRESOLVED);
          }
        }
        productSelectorResponse.setAttributes(attributes);
      }
      return productSelectorResponse;
    } catch (IOException e) {
      log.error("Error occurred: {}", e.getMessage());
      throw new RuntimeException("Failed to validate Selections", e);
    }
  }

  public JsonNode expandedProductSelection(
      String productKey, String variantId, Boolean cached, Boolean staged, String tenant) {
    JsonNode product =
        backboneService.getExpandedProductSelection(productKey, variantId, cached, staged, tenant);
    String categoryId = extractCategoryId(product);

    if (categoryId == null) {
      log.info("No categoryId found for productKey: {}", productKey);
      return product;
    }

    Category[] categories = categoryService.getCategoryWithAncestors(tenant, categoryId);

    if (categories == null || categories.length == 0) {
      log.info("No categories found for categoryId: {}", categoryId);
      return product;
    }

    ObjectNode categoriesNode = ((ObjectNode) product).putObject("categories");
    int counter = 1;
    for (Category category : categories) {
      categoriesNode.put("category" + counter, category.getLocaleName("en"));
      counter++;
    }

    return product;
  }

  private String extractCategoryId(JsonNode product) {
    try {
      JsonNode categories = product.path("masterData").path("current").path("categories");
      if (!categories.isArray() || categories.isEmpty()) {
        return null;
      }
      return categories.get(0).path("id").asText(null);
    } catch (Exception e) {
      log.error("Error extracting categoryId from expanded response", e);
      return null;
    }
  }
}
