package com.tradeprint.product.service.services.indexing;

import com.algolia.api.SearchClient;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tradeprint.product.service.exceptions.AlgoliaIndexingException;
import com.tradeprint.product.service.exceptions.BusinessException;
import com.tradeprint.product.service.models.index.ContentfulProductPage;
import com.tradeprint.product.service.models.index.algolia.AlgoliaProductRecord;
import com.tradeprint.product.service.models.index.request.AddIndexRequest;
import com.tradeprint.product.service.models.index.request.RemoveIndexRequest;
import com.tradeprint.product.service.models.index.response.IndexServiceResponse;
import com.tradeprint.product.service.services.contentful.ContentfulService;
import com.tradeprint.product.service.services.factory.AlgoliaClientFactory;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
@Primary
public class AlgoliaIndexingService implements IndexingService {

  private final ContentfulService contentfulService;
  private final AlgoliaClientFactory algoliaClientFactory;
  private final ObjectMapper objectMapper;

  @Override
  public IndexServiceResponse addIndex(AddIndexRequest request, String tenant) {
    try {
      SearchClient client = algoliaClientFactory.getClient(tenant);
      if (client == null) {
        throw AlgoliaIndexingException.clientNotFound(tenant);
      }

      String indexName = algoliaClientFactory.getIndexName(tenant);

      JSONObject contentfulEntry = contentfulService.fetchEntry(request.getObjectId(), tenant);
      if (contentfulEntry == null
          || !contentfulEntry.has("data")
          || contentfulEntry.get("data") == null) {
        throw new IllegalArgumentException(
            "Invalid Contentful entry data for objectId: " + request.getObjectId());
      }

      JSONObject data = contentfulEntry.getJSONObject("data");
      Object productPageObj = data.get("ProductPage");

      if (!(productPageObj instanceof JSONObject)) {
        throw new IllegalArgumentException(
            "ProductPage data is not available or is invalid for objectId: "
                + request.getObjectId());
      }

      JSONObject productData = data.getJSONObject("ProductPage");
      ContentfulProductPage productPage =
          objectMapper.readValue(productData.toString(), ContentfulProductPage.class);

      // Validate the 'searchable' condition and SEO 'noindex'
      if (isNotSearchable(request, productPage)) {
        return removeIndexFromAlgolia(request.getObjectId(), tenant);
      }

      AlgoliaProductRecord record = buildAlgoliaProductRecord(request, productPage);

      var response = client.saveObject(indexName, record);
      if (response == null) {
        throw AlgoliaIndexingException.objectAdditionFailed(request.getObjectId(), tenant);
      }

      client.waitForTask(indexName, response.getTaskID());
      log.info("SaveIndex response {}", response);
      return buildResponse(response.getTaskID(), "Object added to Algolia Index successfully");

    } catch (BusinessException e) {
      throw e;
    } catch (Exception e) {
      throw AlgoliaIndexingException.unexpectedError(tenant, e.getMessage());
    }
  }

  @Override
  public IndexServiceResponse removeIndex(RemoveIndexRequest request, String tenant) {
    return removeIndexFromAlgolia(request.getObjectId(), tenant);
  }

  private boolean isNotSearchable(AddIndexRequest request, ContentfulProductPage productPage) {
    if ("false".equalsIgnoreCase(request.getSearchable())) {
      return true;
    }

    if (productPage == null || productPage.getSeo() == null) {
      log.warn("ProductPage or its SEO data is null for objectId: {}", request.getObjectId());
      return true;
    }

    String seoRobots = productPage.getSeo().getSeoRobots();
    return seoRobots != null && seoRobots.contains("noindex");
  }

  private AlgoliaProductRecord buildAlgoliaProductRecord(
      AddIndexRequest request, ContentfulProductPage productPage) {

    JsonNode richText =
        productPage.getDescription() != null ? productPage.getDescription().getJson() : null;
    List<String> descriptionList = new ArrayList<>();
    extractTextFromRichText(richText, descriptionList);
    String description = String.join("\n", descriptionList).trim();

    return AlgoliaProductRecord.builder()
        .objectID(request.getObjectId())
        .path(productPage.getPath())
        .imageLink(productPage.getImage() != null ? productPage.getImage().getUrl() : null)
        .description(description)
        .categories(new ArrayList<>()) // TODO: Implement categories logic
        .attributes(new HashMap<>()) // TODO: Implement attributes logic
        .calloutBadge(
            productPage.getCallout() != null && !productPage.getCallout().getItems().isEmpty()
                ? productPage.getCallout().getItems().get(0)
                : null)
        .productKey(
            productPage.getProduct() != null ? productPage.getProduct().getProductKey() : null)
        .displayName(productPage.getDisplayName())
        .build();
  }

  private void extractTextFromRichText(JsonNode node, List<String> textParts) {
    if (node == null) {
      return;
    }

    // If it's a text node, add the value
    if (node.has("nodeType") && "text".equals(node.get("nodeType").asText())) {
      String value = node.get("value").asText();
      if (!value.trim().isEmpty()) {
        textParts.add(value);
      }
      return;
    }

    // If it has a content array, recursively extract text from its children
    if (node.has("content") && node.get("content").isArray()) {
      for (JsonNode childNode : node.get("content")) {
        extractTextFromRichText(childNode, textParts);
      }
    }
  }

  private IndexServiceResponse removeIndexFromAlgolia(String objectId, String tenant) {
    try {
      SearchClient client = algoliaClientFactory.getClient(tenant);
      if (client == null) {
        throw AlgoliaIndexingException.clientNotFound(tenant);
      }

      String indexName = algoliaClientFactory.getIndexName(tenant);
      var response = client.deleteObject(indexName, objectId);

      if (response == null) {
        throw AlgoliaIndexingException.objectDeletionFailed(objectId, tenant);
      }

      client.waitForTask(indexName, response.getTaskID());
      return buildResponse(response.getTaskID(), "Object removed from Algolia Index successfully");

    } catch (BusinessException e) {
      throw e;
    } catch (Exception e) {
      throw AlgoliaIndexingException.unexpectedError(tenant, e.getMessage());
    }
  }

  private IndexServiceResponse buildResponse(Long taskId, String message) {
    return IndexServiceResponse.builder().taskId(taskId).status("Success").message(message).build();
  }
}
