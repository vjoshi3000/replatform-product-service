package com.tradeprint.product.service.services.contentful;

import static com.tradeprint.product.service.enums.ServiceNames.CONTENTFUL_SERVICE;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.tradeprint.product.service.clients.retrofit.ContentfulClient;
import com.tradeprint.product.service.clients.retrofit.ContentfulGraphqlClient;
import com.tradeprint.product.service.constant.ServiceNames;
import com.tradeprint.product.service.exceptions.BusinessException;
import com.tradeprint.product.service.exceptions.ErrorCode;
import com.tradeprint.product.service.exceptions.RateLimitExceededException;
import com.tradeprint.product.service.exceptions.RetrofitResponseCodeHandler;
import com.tradeprint.product.service.models.contentful.*;
import com.tradeprint.product.service.utils.contentful.ContentfulQueryBuilder;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import okhttp3.MediaType;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import org.json.JSONObject;
import org.springframework.http.HttpStatus;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Recover;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import retrofit2.Response;

/**
 * Service handling all Contentful CMS interactions including entry management and version control.
 * <br>
 * Provides methods for CRUD operations, patching, publishing, and querying product entries in
 * Contentful.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class ContentfulService {

  private final ContentfulGraphqlClient contentfulGraphqlClient;
  private final ContentfulClient contentfulClient;
  private final RetrofitResponseCodeHandler responseCodeHandler;

  @SneakyThrows
  public JSONObject queryEntry(String entryId, String tenant) {

    String query = buildProductPageQuery(entryId);
    Response<ResponseBody> response = contentfulGraphqlClient.fetchEntry(tenant, query).execute();
    responseCodeHandler.throwErrorIfResponseNotOk(
        response, CONTENTFUL_SERVICE.serviceName, "Failed to fetch ProductPage from Contentful");
    String jsonString = response.body().string();
    return new JSONObject(jsonString);
  }

  @SneakyThrows
  public ContentfulProduct queryProduct(String entryId, String tenant) {

    String query = buildProductQuery(entryId);
    Response<ContentfulProduct> response =
        contentfulGraphqlClient.queryProduct(tenant, query).execute();
    responseCodeHandler.throwErrorIfResponseNotOk(
        response, CONTENTFUL_SERVICE.serviceName, "Failed to fetch Product from Contentful");
    return response.body();
  }

  @SneakyThrows
  public ContentfulProductPageEntry queryProductPageWithProductId(String productId, String tenant) {
    Map<String, Object> queryParams =
        new ContentfulQueryBuilder()
            .contentType("productPage")
            .filterByField("product.en-GB.sys.id", productId)
            .build();
    Response<ContentfulProductPageQuery> response =
        contentfulClient.queryContentfulProductPage(tenant, queryParams).execute();
    if (response.body() != null
        && response.body().getItems() != null
        && !response.body().getItems().isEmpty()) {
      return response.body().getItems().get(0);
    }
    return null;
  }

  /**
   * Applies patch operations and publishes an entry in one transaction.
   *
   * @param entry Entry to modify
   * @param patchOps JSON patch operations array
   * @param tenant Tenant identifier for space configuration
   */
  @SneakyThrows
  public void patchAndPublishContentfulEntry(
      ContentfulEntry entry, ArrayNode patchOps, String tenant) {
    int currentVersion = entry.getVersion();
    patchContentfulEntry(entry.getId(), patchOps, entry.getContentTypeId(), currentVersion, tenant);
    publishEntry(entry.getId(), currentVersion + 1, tenant);
  }

  /**
   * Creates a new Contentful entry from a draft.
   *
   * @param draft Entry draft with initialization data
   * @param tenant Tenant identifier for target environment
   * @return Created Contentful entry
   */
  @Retryable(
      retryFor = {RateLimitExceededException.class},
      maxAttempts = 3,
      backoff = @Backoff(delay = 1000, multiplier = 2, maxDelay = 10000))
  @SneakyThrows
  public ContentfulEntry createEntry(ContentfulEntryDraft draft, String tenant) {
    Response<ContentfulEntry> response =
        contentfulClient.createEntry(tenant, draft.getEntryType(), draft).execute();
    if (response.code() == HttpStatus.TOO_MANY_REQUESTS.value()) {
      throw new RateLimitExceededException("Contentful Rate Limit Exceeded");
    }
    responseCodeHandler.throwErrorIfResponseNotOk(
        response, ServiceNames.CONTENTFUL_SERVICE, "Failed to create Entry into contentful");
    return response.body();
  }

  @Recover
  public ContentfulEntry recoverCreateEntry(
      Exception e, ContentfulEntryDraft draft, String tenant) {
    if (e instanceof RateLimitExceededException) {
      log.error("Failed to create entry after retries");
      throw new BusinessException(
          ErrorCode.TOO_MANY_REQUESTS,
          "Failed to create entry after retries: " + e.getMessage() + ", Tenant: " + tenant);

    } else if (e instanceof BusinessException) {
      throw (BusinessException) e;
    } else {
      log.error(
          "Unexpected error creating entry for contentful draft - Tenant: {}, Draft: {}, Error: {}",
          tenant,
          draft,
          e.getMessage(),
          e);
      throw new BusinessException(
          ErrorCode.SERVER_ERROR, "Unexpected error during contentful entry creation");
    }
  }

  /**
   * Creates a new Contentful entry with custom EntryId from a draft.
   *
   * @param draft Entry draft with initialization data
   * @param entryId Custom entry ID
   * @param tenant Tenant identifier for target environment
   * @return Created Contentful entry
   */
  @SneakyThrows
  public ContentfulEntry createEntryWithCustomEntryId(
      String entryId, ContentfulEntryDraft draft, String tenant) {
    Response<ContentfulEntry> response =
        contentfulClient
            .createEntryWithCustomEntryId(entryId, tenant, draft.getEntryType(), draft)
            .execute();
    responseCodeHandler.throwErrorIfResponseNotOk(
        response,
        ServiceNames.CONTENTFUL_SERVICE,
        "Failed to create Entry with ID: " + entryId + " into contentful. ");
    return response.body();
  }

  /**
   * Retrieves a Contentful entry by ID.
   *
   * @param entryId Contentful entry ID
   * @param tenant Tenant identifier for space configuration
   * @return Full entry data
   */
  @Retryable(
      retryFor = {RateLimitExceededException.class},
      maxAttempts = 3,
      backoff = @Backoff(delay = 1000, multiplier = 2, maxDelay = 10000))
  @SneakyThrows
  public ContentfulEntry fetchEntry(String entryId, String tenant) {
    Response<ContentfulEntry> response = contentfulClient.fetchEntry(entryId, tenant).execute();

    if (response.code() == HttpStatus.NOT_FOUND.value()) {
      log.warn("Entry {} not found in Contentful for tenant {}", entryId, tenant);
      return null;
    }

    if (response.code() == HttpStatus.TOO_MANY_REQUESTS.value()) {
      throw new RateLimitExceededException("Contentful rate limit exceeded");
    }

    responseCodeHandler.throwErrorIfResponseNotOk(
        response,
        ServiceNames.CONTENTFUL_SERVICE,
        "Failed to fetch entry with ID: " + entryId + " Entry not Found in Contentful");
    return response.body();
  }

  @Recover
  public ContentfulEntry recoverFetchEntry(Exception e, String entryId, String tenant) {

    if (e instanceof RateLimitExceededException) {
      log.error(
          "Failed to fetch entry after retries. Entry ID: {}, Tenant: {}, Error: {}",
          entryId,
          tenant,
          e.getMessage(),
          e);
      throw new BusinessException(
          ErrorCode.TOO_MANY_REQUESTS,
          "Failed to fetch entry after retries: "
              + e.getMessage()
              + " Entry Id: "
              + entryId
              + ", Tenant: "
              + tenant);

    } else if (e instanceof BusinessException) {
      throw (BusinessException) e;
    } else {
      log.error(
          "Unexpected error fetching entry - Entry ID: {}, Tenant: {}, Error: {}",
          entryId,
          tenant,
          e.getMessage(),
          e);
      throw new BusinessException(
          ErrorCode.SERVER_ERROR, "Unexpected error fetching entry: " + entryId);
    }
  }

  /**
   * Publishes an entry to make it publicly available.
   *
   * @param entryId Contentful entry ID
   * @param version Entry version to publish
   * @param tenant Tenant identifier for environment
   */
  @SneakyThrows
  public void publishEntry(String entryId, Integer version, String tenant) {
    int attempt = 0;
    while (attempt < 3) {
      Response<ResponseBody> response =
          contentfulClient.publishEntry(entryId, tenant, version).execute();

      if (response.isSuccessful()) {
        return;
      }

      if (response.code() == 409 && isVersionMismatchError(response)) {
        attempt++;
        version++;
        continue;
      }

      responseCodeHandler.throwErrorIfResponseNotOk(
          response, ServiceNames.CONTENTFUL_SERVICE, "Failed to publish entry into Contentful");
    }
  }

  @SneakyThrows
  public void bulkPublishEntries(List<BulkPublishRequest.Item> items, String tenant) {
    if (items.isEmpty()) return;

    BulkPublishRequest request = new BulkPublishRequest();
    BulkPublishRequest.Entities entities = new BulkPublishRequest.Entities();
    entities.setItems(items);
    request.setEntities(entities);

    Response<ResponseBody> response = contentfulClient.bulkPublish(tenant, request).execute();
    responseCodeHandler.throwErrorIfResponseNotOk(
        response, ServiceNames.CONTENTFUL_SERVICE, "Failed To publish Bulk entry into contentful");
  }

  @SneakyThrows
  public void bulkUnpublishEntries(List<BulkUnpublishRequest.Item> items, String tenant) {
    if (items.isEmpty()) return;

    final int CHUNK_SIZE = 200; // Contentful's bulk operation limit
    List<List<BulkUnpublishRequest.Item>> chunks = new ArrayList<>();

    // Split items into chunks of 200
    for (int i = 0; i < items.size(); i += CHUNK_SIZE) {
      chunks.add(items.subList(i, Math.min(items.size(), i + CHUNK_SIZE)));
    }

    // Process each chunk
    for (List<BulkUnpublishRequest.Item> chunk : chunks) {
      BulkUnpublishRequest request = new BulkUnpublishRequest();
      BulkUnpublishRequest.Entities entities = new BulkUnpublishRequest.Entities();
      entities.setItems(chunk);
      request.setEntities(entities);

      Response<ResponseBody> response = contentfulClient.bulkUnpublish(tenant, request).execute();

      Thread.sleep(2000);

      responseCodeHandler.throwErrorIfResponseNotOk(
          response,
          ServiceNames.CONTENTFUL_SERVICE,
          "Failed To unpublish Bulk entry into contentful");
    }
  }

  /**
   * Applies JSON patch operations to an existing entry.
   *
   * @param entryId Target entry ID
   * @param patchOps JSON patch operations array
   * @param contentType Content type ID for validation
   * @param version Current entry version for optimistic locking
   * @param tenant Tenant configuration identifier
   */
  @SneakyThrows
  public void patchContentfulEntry(
      String entryId, ArrayNode patchOps, String contentType, int version, String tenant) {
    RequestBody patchBody =
        RequestBody.create(patchOps.toString(), MediaType.get("application/json-patch+json"));

    int attempt = 0;
    while (attempt < 3) {
      Response<ResponseBody> response =
          contentfulClient.patchEntry(entryId, tenant, contentType, version, patchBody).execute();

      if (response.isSuccessful()) {
        return;
      }

      if (response.code() == 409 && isVersionMismatchError(response)) {
        attempt++;
        version++;
        continue;
      }

      responseCodeHandler.throwErrorIfResponseNotOk(
          response, ServiceNames.CONTENTFUL_SERVICE, "Failed to update Contentful Entry");
    }
  }
  /**
   * Retrieves the previous version of a product entry.
   *
   * @param productKey Product identifier key
   * @param tenant Tenant space configuration
   * @return Previous product version entry or null if none exists
   */
  @SneakyThrows
  public ContentfulProductEntry getProductByProductKey(String productKey, String tenant) {
    Map<String, Object> queryParams =
        new ContentfulQueryBuilder()
            .contentType("product")
            .filterByField("productKey", productKey)
            .orderBy("productVersion", true) // Descending order
            .limit(1)
            .build();

    Response<ContentfulProductQuery> response =
        contentfulClient.queryContentful(tenant, queryParams).execute();
    responseCodeHandler.throwErrorIfResponseNotOk(response, "Contentful", null);
    ContentfulProductQuery responseBody = response.body();

    if (responseBody == null || responseBody.getTotal() < 1 || responseBody.getItems().isEmpty()) {
      log.info("No product exist with productKey : {}", productKey);
      return null;
    }

    return responseBody.getItems().get(0);
  }

  /**
   * Retrieves all products by product key.
   *
   * @param productKey Product identifier key
   * @param tenant Tenant space configuration
   * @return Previous product version entry or null if none exists
   */
  @SneakyThrows
  public List<ContentfulProductEntry> getAllProductsByProductKey(String productKey, String tenant) {
    Map<String, Object> queryParams =
        new ContentfulQueryBuilder()
            .contentType("product")
            .filterByField("productKey", productKey)
            .build();

    Response<ContentfulProductQuery> response =
        contentfulClient.queryContentful(tenant, queryParams).execute();
    responseCodeHandler.throwErrorIfResponseNotOk(response, "Contentful", null);
    ContentfulProductQuery responseBody = response.body();

    if (responseBody == null || responseBody.getTotal() < 1 || responseBody.getItems().isEmpty()) {
      log.info("No product exist with productKey : {}", productKey);
      return null;
    }

    return responseBody.getItems();
  }

  /**
   * Retrieves the previous version of a product entry.
   *
   * @param variantKey Product identifier key
   * @param tenant Tenant space configuration
   * @return Previous product version entry or null if none exists
   */
  @SneakyThrows
  public ContentfulProductEntry getProductByVariantKey(String variantKey, String tenant) {
    Map<String, Object> queryParams =
        new ContentfulQueryBuilder()
            .contentType("product")
            .filterByField("variantKey", variantKey)
            .orderBy("productVersion", true) // Descending order
            .limit(1)
            .build();

    Response<ContentfulProductQuery> response =
        contentfulClient.queryContentful(tenant, queryParams).execute();
    responseCodeHandler.throwErrorIfResponseNotOk(response, "Contentful", null);
    ContentfulProductQuery responseBody = response.body();

    if (responseBody == null || responseBody.getTotal() < 1 || responseBody.getItems().isEmpty()) {
      log.info("No product exist with variantKey: {}", variantKey);
      return null;
    }

    return responseBody.getItems().get(0);
  }

  @SneakyThrows
  public void unpublishAndDeleteEntryByEntryId(String entryId, Integer version, String tenant) {
    // Unpublish entry
    contentfulClient.unpublishEntry(entryId, tenant, version).execute();

    Response<ContentfulEntry> response = contentfulClient.deleteEntry(entryId, tenant).execute();
    responseCodeHandler.throwErrorIfResponseNotOk(response, "Contentful", null);
  }

  @Retryable(
      retryFor = {RateLimitExceededException.class},
      maxAttempts = 3,
      backoff = @Backoff(delay = 1000, multiplier = 2, maxDelay = 10000))
  @SneakyThrows
  public void deleteEntryByEntryId(String entryId, String tenant) {

    Response<ContentfulEntry> response = contentfulClient.deleteEntry(entryId, tenant).execute();

    if (response.code() == HttpStatus.TOO_MANY_REQUESTS.value()) {
      throw new RateLimitExceededException("Contentful rate limit exceeded");
    }

    responseCodeHandler.throwErrorIfResponseNotOk(response, "Contentful", null);
  }

  @Recover
  public void recoverDeleteEntryByEntryId(Exception e, String entryId, String tenant) {

    if (e instanceof RateLimitExceededException) {
      log.error(
          "Failed to delete entry after retries. Entry ID: {}, Tenant: {}, Error: {}",
          entryId,
          tenant,
          e.getMessage(),
          e);

      throw new BusinessException(
          ErrorCode.TOO_MANY_REQUESTS,
          "Failed to delete entry after retries. Entry ID: " + entryId + ", Tenant: " + tenant);
    } else if (e instanceof BusinessException) {
      throw (BusinessException) e;
    } else {
      log.error(
          "Unexpected error deleting entry - Entry ID: {}, Tenant: {}, Error: {}",
          entryId,
          tenant,
          e.getMessage(),
          e); // Full stack trace
      throw new BusinessException(
          ErrorCode.SERVER_ERROR, "Unexpected error deleting entry: " + entryId);
    }
  }

  private String buildProductPageQuery(String entryId) {
    return "query { ProductPage: productPage(id: \""
        + entryId
        + "\", locale: \"en-GB\") { "
        + "displayName: name "
        + "path: alias "
        + "image: searchableImage { url } "
        + "product { productKey } "
        + "seo { seoRobots seoDescription } "
        + "description: searchableDescription { json } "
        + "callout: calloutBadgesCollection(limit: 1) { "
        + "items { name badgeText badgePromotionStartDate badgePromotionEndDate badgeColorVariant } "
        + "} "
        + "} "
        + "}";
  }

  private String buildProductQuery(String entryId) {
    return "query { product: product(id: \""
        + entryId
        + "\", locale: \"en-GB\") { "
        + "productName: productName "
        + "attributesCollection {\n"
        + "      attribute: items {\n"
        + "        attributeName\n"
        + "        attributeValuesCollection {\n"
        + "          attributeValue: items {\n"
        + "            attributeValueName\n"
        + "          }\n"
        + "        }\n"
        + "      }\n"
        + "    }\n"
        + "  }\n"
        + "}";
  }

  private boolean isVersionMismatchError(Response<ResponseBody> response) throws IOException {
    if (response.errorBody() != null) {
      String errorBody = response.errorBody().string();
      return errorBody.contains("\"id\":\"VersionMismatch\"");
    }
    return false;
  }
}
