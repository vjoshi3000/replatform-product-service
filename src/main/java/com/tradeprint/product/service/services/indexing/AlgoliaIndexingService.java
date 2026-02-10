package com.tradeprint.product.service.services.indexing;

import com.algolia.api.SearchClient;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tradeprint.product.service.exceptions.AlgoliaIndexingException;
import com.tradeprint.product.service.exceptions.BusinessException;
import com.tradeprint.product.service.models.contentful.ContentfulProduct;
import com.tradeprint.product.service.models.index.ContentfulProductPage;
import com.tradeprint.product.service.models.index.algolia.AlgoliaProductRecord;
import com.tradeprint.product.service.models.index.algolia.CalloutBadge;
import com.tradeprint.product.service.models.index.request.AddIndexRequest;
import com.tradeprint.product.service.models.index.request.ReindexRequest;
import com.tradeprint.product.service.models.index.response.IndexServiceResponse;
import com.tradeprint.product.service.services.SlackNotificationService;
import com.tradeprint.product.service.services.contentful.ContentfulService;
import com.tradeprint.product.service.services.factory.AlgoliaClientFactory;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service("algoliaIndexingService")
@Slf4j
@RequiredArgsConstructor
@Primary
public class AlgoliaIndexingService implements IndexingService {

  private final ContentfulService contentfulService;
  private final AlgoliaClientFactory algoliaClientFactory;
  private final RedisTemplate<String, String> redisTemplate;
  private final ObjectMapper objectMapper;
  private final IndexSchedulerService indexSchedulerService;
  private final SlackNotificationService slackNotificationService;

  private static final String REINDEX_PENDING_KEY = "algolia:reindex:pending:";

  @Async("webhookTaskExecutor")
  public void addIndexAsync(AddIndexRequest request, String tenant) {
    try {
      String productPageId = resolveProductPageId(request, tenant);

      if (productPageId == null) {
        log.warn(
            "Could not resolve productPageId for: tenant={} type={} id={}",
            tenant,
            request.getContentType(),
            request.getObjectId());
        return;
      }

      log.info("Resolved to productPageId: {} for tenant: {}", productPageId, tenant);

      // Delegate scheduling to ReindexSchedulerService
      indexSchedulerService.queueIndex(
          tenant, request.getEnvironment(), productPageId, "algoliaIndexingService");

    } catch (Exception e) {
      slackNotificationService.sendIndexQueueFailureNotification(
          tenant,
          request.getContentType().getValue(),
          request.getObjectId(),
          request.getEnvironment(),
          e);
    }
  }

  public void processIndexQueue(String tenant, String environment) {
    String tenantEnvKey = tenant + ":" + environment;
    String redisKey = REINDEX_PENDING_KEY + tenantEnvKey;

    // Get all unique productPageIds
    Set<String> productPageIds = null;
    try {
      productPageIds = redisTemplate.opsForSet().members(redisKey);
    } catch (Exception e) {
      log.warn("Failed to read pending set {}: {}", redisKey, e.getMessage());
    }

    if (productPageIds == null || productPageIds.isEmpty()) {
      log.info("No productPages to reindex for tenant={} env={}", tenant, environment);
      return;
    }

    log.info(
        "Processing {} unique productPages for tenant={} env={}",
        productPageIds.size(),
        tenant,
        environment);

    // Clear the queue in Redis first to avoid re-processing in case of retries
    try {
      redisTemplate.delete(redisKey);
    } catch (Exception e) {
      log.warn("Failed to delete redis queue key {}: {}", redisKey, e.getMessage());
    }

    // Process each productPage
    int successCount = 0;
    int failCount = 0;

    for (String productPageId : productPageIds) {
      try {

        addIndex(productPageId, environment, tenant);
        successCount++;
        log.info("✓ Successfully reindexed productPage: {} for tenant: {}", productPageId, tenant);

      } catch (Exception e) {
        failCount++;
        log.error("✗ Failed to reindex productPage: {} for tenant: {}", productPageId, tenant, e);
      }
    }

    log.info(
        "Reindex completed for tenant={} env={} - Success: {}, Failed: {}",
        tenant,
        environment,
        successCount,
        failCount);
  }

  private void addIndex(String productPageId, String environment, String tenant) {
    try {
      SearchClient client = algoliaClientFactory.getClient(tenant);
      if (client == null) {
        throw AlgoliaIndexingException.clientNotFound(tenant);
      }

      JSONObject contentfulEntry = contentfulService.queryEntry(productPageId, tenant);
      if (contentfulEntry == null
          || !contentfulEntry.has("data")
          || contentfulEntry.get("data") == null) {
        throw new IllegalArgumentException(
            "Invalid Contentful entry data for objectId: " + productPageId);
      }

      JSONObject data = contentfulEntry.getJSONObject("data");
      Object productPageObj = data.get("ProductPage");

      if (!(productPageObj instanceof JSONObject)) {
        throw new IllegalArgumentException(
            "ProductPage data is not available or is invalid for objectId: " + productPageId);
      }

      JSONObject productData = data.getJSONObject("ProductPage");
      ContentfulProductPage productPage =
          objectMapper.readValue(productData.toString(), ContentfulProductPage.class);

      // Validate the 'searchable' condition and SEO 'noindex'
      if (!isSearchable(productPage)) {
        removeIndexFromAlgolia(productPageId, environment, tenant);
        return;
      }

      AlgoliaProductRecord algoliaProductRecord =
          buildAlgoliaProductRecord(productPageId, productPage);

      String indexName = algoliaClientFactory.getIndexName(environment);
      var response = client.saveObject(indexName, algoliaProductRecord);
      if (response == null) {
        throw AlgoliaIndexingException.objectAdditionFailed(productPageId, tenant);
      }

      client.waitForTask(indexName, response.getTaskID());
      log.info("SaveIndex response {}", response);

    } catch (BusinessException e) {
      throw e;
    } catch (Exception e) {
      throw AlgoliaIndexingException.unexpectedError(tenant, e.getMessage());
    }
  }

  private String resolveProductPageId(AddIndexRequest request, String tenant) {
    return switch (request.getContentType()) {
      case PRODUCT_PAGE -> request.getObjectId();
      case ATTRIBUTE -> contentfulService.getProductPageIdFromAttribute(
          request.getObjectId(), tenant);
      case ATTRIBUTE_VALUE -> contentfulService.getProductPageIdFromAttributeValue(
          request.getObjectId(), tenant);
      case PRODUCT -> contentfulService.getProductPageIdFromProduct(request.getObjectId(), tenant);
      case SEARCHABLE_CONTENT -> contentfulService.getProductPageIdFromSearchableContent(
          request.getObjectId(), tenant);
      case SEO -> contentfulService.getProductPageIdFromSeo(request.getObjectId(), tenant);

      default -> throw new IllegalArgumentException(
          "Unsupported contentType: " + request.getContentType());
    };
  }

  @Override
  public IndexServiceResponse removeIndex(String objectId, String environment, String tenant) {
    return removeIndexFromAlgolia(objectId, environment, tenant);
  }

  @Override
  public IndexServiceResponse reindexAll(String tenant, ReindexRequest request) {

    try {
      log.info("Starting full re-index for tenant={}", tenant);

      List<String> allProductPageIds = contentfulService.fetchAllProductPageIds(tenant);
      log.info("Total ProductPage entries found for reindex: {}", allProductPageIds.size());

      int successCount = 0;
      int failureCount = 0;

      for (String id : allProductPageIds) {
        try {
          addIndex(id, request.getEnvironment(), tenant);
          successCount++;
        } catch (Exception ex) {
          log.error(
              "Failed to reindex ProductPage id={}, tenant={}. Error={}",
              id,
              tenant,
              ex.getMessage());
          failureCount++;
        }
      }

      return IndexServiceResponse.builder()
          .message("Reindex completed")
          .successCount(successCount)
          .failureCount(failureCount)
          .build();

    } catch (Exception e) {
      throw new BusinessException("Reindex all failed: " + e.getMessage());
    }
  }

  private boolean isSearchable(ContentfulProductPage productPage) {
    if (productPage == null) {
      log.warn("ProductPage is null");
      return false;
    }

    if (!productPage.isSearchable()) {
      return false;
    }

    if (productPage.getSeo() == null) {
      log.warn("ProductPage SEO data is null for product : {}", productPage.getDisplayName());
      return false;
    }

    String seoRobots = productPage.getSeo().getSeoRobots();
    // Return true if seoRobots is null or does NOT contain "noindex"
    return seoRobots == null || !seoRobots.toLowerCase().contains("noindex");
  }

  private AlgoliaProductRecord buildAlgoliaProductRecord(
      String productPageId, ContentfulProductPage productPage) {
    ContentfulProductPage.SearchableContent searchableContent = productPage.getSearchableContent();
    AlgoliaProductRecord.AlgoliaProductRecordBuilder builder = AlgoliaProductRecord.builder();

    if (searchableContent != null) {
      mapPriceFields(searchableContent, builder);

      if (searchableContent.getSearchableDescription() != null) {
        String formattedDesc =
            extractDescription(searchableContent.getSearchableDescription().getJson());
        builder.description(formattedDesc);
        builder.descriptionJson(searchableContent.getSearchableDescription().getJson());
      }
    }

    List<Map<String, List<String>>> formattedAttributes = new ArrayList<>();

    if (productPage.getProduct() != null && productPage.getProduct().getAttributes() != null) {

      for (ContentfulProduct.ProductAttribute attr : productPage.getProduct().getAttributes()) {

        String attrName =
            (attr.getAttributeAlias() != null && !attr.getAttributeAlias().isBlank())
                ? attr.getAttributeAlias()
                : attr.getAttributeName();

        List<String> values =
            Optional.ofNullable(attr.getAttributeValues()).orElseGet(List::of).stream()
                .map(
                    v -> {
                      String alias = v.getAttributeValueAlias();
                      return (alias != null && !alias.isBlank())
                          ? alias
                          : v.getAttributeValueName();
                    })
                .toList();

        if (!values.isEmpty()) {
          Map<String, List<String>> entry = new LinkedHashMap<>();
          entry.put(attrName, values);
          formattedAttributes.add(entry);
        }
      }
    }

    String path = searchableContent != null ? searchableContent.getPath() : null;

    String imageLink =
        (searchableContent != null && searchableContent.getSearchableImage() != null)
            ? searchableContent.getSearchableImage().getUrl()
            : null;

    CalloutBadge calloutBadge =
        (searchableContent != null
                && searchableContent.getCallout() != null
                && !searchableContent.getCallout().getItems().isEmpty())
            ? searchableContent.getCallout().getItems().get(0)
            : null;

    String alias = searchableContent != null ? searchableContent.getSearchableAlias() : null;

    builder
        .objectID(productPageId)
        .path(path)
        .imageLink(imageLink)
        .attributes(formattedAttributes)
        .calloutBadge(calloutBadge)
        .productKey(
            productPage.getProduct() != null ? productPage.getProduct().getProductKey() : null)
        .displayName(productPage.getDisplayName())
        .alias(alias);

    return builder.build();
  }

  private void mapPriceFields(
      ContentfulProductPage.SearchableContent content,
      AlgoliaProductRecord.AlgoliaProductRecordBuilder builder) {

    if (content.getSearchableMinimumPrice() != null) {

      BigDecimal priceInPounds =
          new BigDecimal(content.getSearchableMinimumPrice()).divide(new BigDecimal(100));

      String priceString;

      if (content.getSearchableQuantityPerMinimumPrice() != null) {
        priceString =
            String.format(
                "Qty %d From: £%.2f ex. VAT",
                content.getSearchableQuantityPerMinimumPrice(), priceInPounds);
      } else {
        priceString = String.format("Starting From: £%.2f ex. VAT", priceInPounds);
      }

      builder.formattedPriceBundle(priceString);
    }

    String fromPriceStr = content.getSearchableFromUnitPrice();
    String toPriceStr = content.getSearchableToUnitPrice();

    if (fromPriceStr != null && !fromPriceStr.isEmpty()) {
      try {
        BigDecimal fromPrice = new BigDecimal(fromPriceStr).divide(new BigDecimal(100));

        StringBuilder unitCostBuilder = new StringBuilder("Unit Cost: ");
        unitCostBuilder.append(String.format("£%.2f", fromPrice));

        if (toPriceStr != null && !toPriceStr.isEmpty() && !toPriceStr.equals(fromPriceStr)) {
          BigDecimal toPrice = new BigDecimal(toPriceStr).divide(new BigDecimal(100));
          unitCostBuilder.append(" - ").append(String.format("£%.2f", toPrice));
        }

        builder.formattedUnitCost(unitCostBuilder.toString());

      } catch (NumberFormatException e) {
      }
    }
  }

  // --- Rich Text Extraction Logic ---

  public String extractDescription(JsonNode richTextRoot) {
    if (richTextRoot == null) return null;
    StringBuilder sb = new StringBuilder();
    extractTextRecursive(richTextRoot, sb, false);
    return sb.toString().trim();
  }

  private void extractTextRecursive(JsonNode node, StringBuilder sb, boolean isListItem) {
    if (node == null) return;

    String nodeType = node.has("nodeType") ? node.get("nodeType").asText() : "";

    if ("text".equals(nodeType)) {
      String value = node.get("value").asText();
      if (!value.trim().isEmpty()) {
        sb.append(value);
      }
      return;
    }

    boolean childIsListItem = false;

    if ("unordered-list".equals(nodeType)) {
    } else if ("list-item".equals(nodeType)) {
      sb.append("• "); // Add Bullet
      childIsListItem = true;
    }

    if (node.has("content") && node.get("content").isArray()) {
      for (JsonNode childNode : node.get("content")) {
        extractTextRecursive(childNode, sb, childIsListItem);
      }
    }

    if ("paragraph".equals(nodeType)) {
      if (isListItem) {
        sb.append("\n");
      } else {
        sb.append("\n\n");
      }
    }
  }

  private IndexServiceResponse removeIndexFromAlgolia(
      String objectId, String environment, String tenant) {
    try {
      SearchClient client = algoliaClientFactory.getClient(tenant);
      if (client == null) {
        throw AlgoliaIndexingException.clientNotFound(tenant);
      }

      String indexName = algoliaClientFactory.getIndexName(environment);
      var response = client.deleteObject(indexName, objectId);

      if (response == null) {
        throw AlgoliaIndexingException.objectDeletionFailed(objectId, tenant);
      }

      client.waitForTask(indexName, response.getTaskID());
      return IndexServiceResponse.builder()
          .taskId(response.getTaskID())
          .status("Success")
          .message("Object removed from Algolia Index successfully")
          .build();

    } catch (BusinessException e) {
      throw e;
    } catch (Exception e) {
      throw AlgoliaIndexingException.unexpectedError(tenant, e.getMessage());
    }
  }
}
