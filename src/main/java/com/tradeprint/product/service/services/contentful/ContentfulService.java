package com.tradeprint.product.service.services.contentful;

import static com.tradeprint.product.service.constant.ContentfulConstant.ATTRIBUTE_CONTENT_TYPE;
import static com.tradeprint.product.service.constant.ContentfulConstant.ATTRIBUTE_VALUE_CONTENT_TYPE;
import static com.tradeprint.product.service.constant.ContentfulConstant.CATEGORY_PAGE_CONTENT_TYPE;
import static com.tradeprint.product.service.constant.ContentfulConstant.LOCALE_EN_GB;
import static com.tradeprint.product.service.constant.ContentfulConstant.PRODUCT_CONTENT_TYPE;
import static com.tradeprint.product.service.constant.ContentfulConstant.PRODUCT_PAGE_CONTENT_TYPE;
import static com.tradeprint.product.service.constant.PPAGConstants.AUDIENCE_FEMALE;
import static com.tradeprint.product.service.constant.PPAGConstants.AUDIENCE_KIDS;
import static com.tradeprint.product.service.constant.PPAGConstants.AUDIENCE_MALE;
import static com.tradeprint.product.service.constant.PPAGConstants.AUDIENCE_UNISEX;
import static com.tradeprint.product.service.constant.PPAGConstants.PPAG_ATTRIBUTE_CATEGORY;
import static com.tradeprint.product.service.constant.PPAGConstants.PPAG_ATTRIBUTE_NAME;
import static com.tradeprint.product.service.constant.PPAGConstants.PPAG_ATTRIBUTE_TYPE;
import static com.tradeprint.product.service.constant.PPAGConstants.PPAG_AUDIENCE_ALIAS_FIELD;
import static com.tradeprint.product.service.constant.PPAGConstants.PPAG_AUDIENCE_ATTRIBUTES_FIELD;
import static com.tradeprint.product.service.constant.PPAGConstants.PPAG_AUDIENCE_NAME_FIELD;
import static com.tradeprint.product.service.constant.PPAGConstants.PPAG_GROUPED_ATTRIBUTE_CONTENT_TYPE;
import static com.tradeprint.product.service.constant.PPAGConstants.PPAG_KEYWORDS;
import static com.tradeprint.product.service.constant.PPAGConstants.PPAG_PREFIX;
import static com.tradeprint.product.service.constant.PPAGConstants.PPAG_SUFFIX;
import static com.tradeprint.product.service.constant.ServiceNames.CONTENTFUL_SERVICE;
import static com.tradeprint.product.service.enums.ContentfulContentType.PRODUCT;

import com.contentful.java.cda.CDAArray;
import com.contentful.java.cda.CDAEntry;
import com.contentful.java.cma.model.CMAEntry;
import com.contentful.java.cma.model.CMALink;
import com.contentful.java.cma.model.CMAResource;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.google.gson.internal.LinkedTreeMap;
import com.tradeprint.product.service.clients.retrofit.ContentfulClient;
import com.tradeprint.product.service.clients.retrofit.ContentfulGraphqlClient;
import com.tradeprint.product.service.exceptions.BusinessException;
import com.tradeprint.product.service.exceptions.ErrorCode;
import com.tradeprint.product.service.exceptions.RateLimitExceededException;
import com.tradeprint.product.service.exceptions.RetrofitResponseCodeHandler;
import com.tradeprint.product.service.models.commercetools.CommercetoolsProductAttribute;
import com.tradeprint.product.service.models.commercetools.CommercetoolsProductAttributeValue;
import com.tradeprint.product.service.models.commercetools.CommercetoolsProductVariant;
import com.tradeprint.product.service.models.contentful.*;
import com.tradeprint.product.service.services.configuration.TenantConfigurationService;
import com.tradeprint.product.service.utils.contentful.ContentfulQueryBuilder;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import okhttp3.MediaType;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import org.json.JSONArray;
import org.json.JSONObject;
import org.springframework.http.HttpStatus;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Recover;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import retrofit2.Response;

/**
 * Service handling all Contentful CMS interactions including entry management and version control.
 *
 * <p>This service provides methods for performing CRUD operations, patching, publishing, and
 * querying product entries in Contentful.
 *
 * <p><strong>Retry Behavior:</strong> Some methods that interact with Contentful APIs implement
 * retry logic for {@link RateLimitExceededException} with the following characteristics:
 *
 * <ul>
 *   <li>Maximum 5 retry attempts
 *   <li>Exponential backoff starting at 1 second
 *   <li>Backoff multiplier of 2 (doubles each retry)
 *   <li>Maximum backoff delay of 16 seconds
 * </ul>
 *
 * <p>Methods that has retry logic has a corresponding recovery method (annotated with
 * {@code @Recover}) that handles failures after all retries are exhausted by throwing an
 * appropriate {@link BusinessException}.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class ContentfulService {

  private final ContentfulGraphqlClient contentfulGraphqlClient;
  private final ContentfulClient contentfulClient;
  private final RetrofitResponseCodeHandler responseCodeHandler;
  private final ContentfulEntryService contentfulEntryService;
  private final TenantConfigurationService tenantConfigurationService;

  /**
   * Queries a Contentful entry by its ID for a specific tenant.
   *
   * <p>If all retry attempts fail, the {@link #recoverQueryEntry(Exception, String, String)} method
   * is invoked.
   *
   * @param entryId the ID of the entry to query
   * @param tenant the tenant for which the entry is being queried
   * @return a {@link JSONObject} representing the queried Contentful entry
   * @throws RateLimitExceededException if rate limiting persists beyond retries
   * @throws BusinessException for unexpected or business-related errors
   */
  @Retryable(
      retryFor = {RateLimitExceededException.class},
      maxAttempts = 5,
      backoff = @Backoff(delay = 1000, multiplier = 2, maxDelay = 16000))
  @SneakyThrows
  public JSONObject queryEntry(String entryId, String tenant) {

    String query = buildProductPageQuery(entryId);
    Response<ResponseBody> response = contentfulGraphqlClient.fetchEntry(tenant, query).execute();
    if (response.code() == HttpStatus.TOO_MANY_REQUESTS.value()) {
      throw new RateLimitExceededException("Failed to query entry. Contentful rate limit exceeded");
    }
    responseCodeHandler.throwErrorIfResponseNotOk(
        response, CONTENTFUL_SERVICE, "Failed to query Entry from Contentful.");
    String jsonString = response.body().string();
    return new JSONObject(jsonString);
  }

  /**
   * Queries a Contentful entry by its ID and content type for a specific tenant.
   *
   * <p>This method provides a flexible way to query any content type in Contentful, unlike the
   * hardcoded product page query. It builds a dynamic GraphQL query based on the specified content
   * type and entry ID.
   *
   * <p>If all retry attempts fail, the {@link #recoverQueryEntryByContentType(Exception, String,
   * String, String)} method is invoked.
   *
   * @param entryId the ID of the entry to query
   * @param contentType the content type to query (e.g., "productPage" and "categoryPage")
   * @param tenant the tenant for which the entry is being queried
   * @return a {@link JSONObject} representing the queried Contentful entry
   * @throws RateLimitExceededException if rate limiting persists beyond retries
   * @throws BusinessException for unexpected or business-related errors
   */
  @Retryable(
      retryFor = {RateLimitExceededException.class},
      maxAttempts = 5,
      backoff = @Backoff(delay = 1000, multiplier = 2, maxDelay = 16000))
  @SneakyThrows
  public JSONObject queryEntryByContentType(String entryId, String contentType, String tenant) {

    String query = "";

    if (contentType.equals(PRODUCT_PAGE_CONTENT_TYPE)) {
      query = buildProductPageQuery(entryId);
    } else if (contentType.equals(CATEGORY_PAGE_CONTENT_TYPE)) {
      query = buildCategoryPageQuery(entryId);
    }

    Response<ResponseBody> response = contentfulGraphqlClient.fetchEntry(tenant, query).execute();
    if (response.code() == HttpStatus.TOO_MANY_REQUESTS.value()) {
      throw new RateLimitExceededException(
          "Failed to query entry by content type. Contentful rate limit exceeded");
    }
    responseCodeHandler.throwErrorIfResponseNotOk(
        response, CONTENTFUL_SERVICE, "Failed to query Entry by content type from Contentful.");
    String jsonString = response.body().string();
    return new JSONObject(jsonString);
  }

  /**
   * Recovery method for {@link #queryEntryByContentType(String, String, String)} when all retry
   * attempts fail.
   *
   * @param e the exception that caused the retry to fail
   * @param entryId the ID of the entry that was being queried
   * @param contentType the content type that was being queried
   * @param tenant the tenant for which the entry was being queried
   * @return never returns normally — always throws a {@link BusinessException}
   * @throws BusinessException indicating either too many requests or an internal server error
   */
  @Recover
  public JSONObject recoverQueryEntryByContentType(
      Exception e, String entryId, String contentType, String tenant) {
    if (e instanceof RateLimitExceededException) {
      log.error("Failed to query entry by content type after retries");
      throw new BusinessException(
          ErrorCode.TOO_MANY_REQUESTS,
          "Failed to query entry by content type after retries: "
              + e.getMessage()
              + " EntryId: "
              + entryId
              + ", ContentType: "
              + contentType
              + ", Tenant: "
              + tenant);

    } else if (e instanceof BusinessException) {
      throw (BusinessException) e;
    } else {
      log.error(
          "Unexpected error while querying entry by content type - Tenant: {}, EntryId: {}, ContentType: {}, Error: {}",
          tenant,
          entryId,
          contentType,
          e.getMessage(),
          e);
      throw new BusinessException(
          ErrorCode.SERVER_ERROR,
          "Unexpected error during querying of contentful entry by content type: "
              + e.getMessage()
              + " EntryId: "
              + entryId
              + ", ContentType: "
              + contentType
              + ", Tenant: "
              + tenant);
    }
  }

  /**
   * @param e the exception that caused the retry to fail
   * @param entryId the ID of the entry that was being queried
   * @param tenant the tenant for which the entry was being queried
   * @return never returns normally — always throws a {@link BusinessException}
   * @throws BusinessException indicating either too many requests or an internal server error
   */
  @Recover
  public JSONObject recoverQueryEntry(Exception e, String entryId, String tenant) {
    if (e instanceof RateLimitExceededException) {
      log.error("Failed to query entry after retries");
      throw new BusinessException(
          ErrorCode.TOO_MANY_REQUESTS,
          "Failed to query entry after retries: "
              + e.getMessage()
              + " EntryId: "
              + entryId
              + ", Tenant: "
              + tenant);

    } else if (e instanceof BusinessException) {
      throw (BusinessException) e;
    } else {
      log.error(
          "Unexpected error while querying entry - Tenant: {}, EntryId: {}, Error: {}",
          tenant,
          entryId,
          e.getMessage(),
          e);
      throw new BusinessException(
          ErrorCode.SERVER_ERROR,
          "Unexpected error during querying of contentful entry: "
              + e.getMessage()
              + " EntryId: "
              + entryId
              + ", Tenant: "
              + tenant);
    }
  }

  @SneakyThrows
  public ContentfulProduct queryProduct(String entryId, String tenant) {
    String query = buildProductQuery(entryId);
    Response<ContentfulProduct> response =
        contentfulGraphqlClient.queryProduct(tenant, query).execute();
    responseCodeHandler.throwErrorIfResponseNotOk(
        response, CONTENTFUL_SERVICE, "Failed to query Product from Contentful.");
    return response.body();
  }

  /**
   * Recovery method for {@link #queryProduct(String, String)} when retries are exhausted.
   *
   * <p>This handles specific known exceptions like {@link RateLimitExceededException} and wraps
   * other unexpected errors into a {@link BusinessException}.
   *
   * @param e the exception thrown during query retries
   * @param entryId the product entry ID involved in the query
   * @param tenant the tenant for which the product was being queried
   * @return never returns normally — always throws a {@link BusinessException}
   * @throws BusinessException indicating either too many requests or an internal server error
   */
  @Recover
  public ContentfulProduct recoverQueryProduct(Exception e, String entryId, String tenant) {
    if (e instanceof RateLimitExceededException) {
      log.error("Failed to query product after retries");
      throw new BusinessException(
          ErrorCode.TOO_MANY_REQUESTS,
          "Failed to query product after retries: "
              + e.getMessage()
              + " EntryId: "
              + entryId
              + ", Tenant: "
              + tenant);

    } else if (e instanceof BusinessException) {
      throw (BusinessException) e;
    } else {
      log.error(
          "Unexpected error occurred while querying product - Tenant: {}, EntryId: {}, Error: {}",
          tenant,
          entryId,
          e.getMessage(),
          e);
      throw new BusinessException(
          ErrorCode.SERVER_ERROR,
          "Unexpected error during querying contentful product: "
              + e.getMessage()
              + " EntryId: "
              + entryId
              + ", Tenant: "
              + tenant);
    }
  }

  /**
   * Queries a Contentful product page entry using the given product ID and tenant.
   *
   * <p>It uses the Contentful query builder {@link ContentfulQueryBuilder} to construct a query
   * filtering product pages by the product ID, then returns the first matching {@link
   * ContentfulProductPageEntry}, or {@code null} if none found.
   *
   * <p>On repeated failure, the {@link #recoverQueryProductPageWithProductId(Exception, String,
   * String)} method is invoked.
   *
   * @param productId the product ID used to filter the product page
   * @param tenant the tenant in whose context the query is performed
   * @return the first matching {@link ContentfulProductPageEntry}, or {@code null} if no match is
   *     found
   * @throws RateLimitExceededException if rate limits are exceeded after retry attempts
   * @throws BusinessException for other business or server errors
   */
  @Retryable(
      retryFor = {RateLimitExceededException.class},
      maxAttempts = 5,
      backoff = @Backoff(delay = 1000, multiplier = 2, maxDelay = 16000))
  @SneakyThrows
  public ContentfulProductPageEntry queryProductPageWithProductId(String productId, String tenant) {
    Map<String, Object> queryParams =
        new ContentfulQueryBuilder()
            .contentType("productPage")
            .filterByField("product.en-GB.sys.id", productId)
            .build();
    Response<ContentfulProductPageQuery> response =
        contentfulClient.queryContentfulProductPage(tenant, queryParams).execute();
    if (response.code() == HttpStatus.TOO_MANY_REQUESTS.value()) {
      throw new RateLimitExceededException(
          "Failed to query product page with product id. Contentful rate limit exceeded");
    }
    if (response.body() != null
        && response.body().getItems() != null
        && !response.body().getItems().isEmpty()) {
      return response.body().getItems().get(0);
    }
    return null;
  }

  @SneakyThrows
  public List<String> fetchAllProductPageIds(String tenant) {

    final int PAGE_SIZE = 500;
    int skip = 0;

    List<String> ids = new ArrayList<>();

    while (true) {

      String query =
          """
              {
                productPageCollection(limit: %d, skip: %d) {
                  items {
                    sys { id }
                  }
                }
              }
              """
              .formatted(PAGE_SIZE, skip);

      Response<ResponseBody> response = contentfulGraphqlClient.fetchEntry(tenant, query).execute();

      responseCodeHandler.throwErrorIfResponseNotOk(
          response, CONTENTFUL_SERVICE, "Failed to fetch ProductPage list");

      String json = response.body().string();
      JSONObject obj =
          new JSONObject(json).getJSONObject("data").getJSONObject("productPageCollection");

      JSONArray items = obj.optJSONArray("items");

      if (items == null || items.isEmpty()) {
        break;
      }

      for (int i = 0; i < items.length(); i++) {
        JSONObject item = items.getJSONObject(i);
        String id = item.getJSONObject("sys").getString("id");
        ids.add(id);
      }

      // Pagination: If less than PAGE_SIZE returned, no more pages left
      if (items.length() < PAGE_SIZE) {
        break;
      }

      skip += PAGE_SIZE;
    }

    return ids;
  }

  @SneakyThrows
  public List<String> fetchAllCategoryPageIds(String tenant) {

    final int PAGE_SIZE = 500;
    int skip = 0;

    List<String> ids = new ArrayList<>();

    while (true) {

      String query =
          """
              {
                categoryPageCollection(limit: %d, skip: %d) {
                  items {
                    sys { id }
                  }
                }
              }
              """
              .formatted(PAGE_SIZE, skip);

      Response<ResponseBody> response = contentfulGraphqlClient.fetchEntry(tenant, query).execute();

      responseCodeHandler.throwErrorIfResponseNotOk(
          response, CONTENTFUL_SERVICE, "Failed to fetch CategoryPage list");

      String json = response.body().string();
      JSONObject obj =
          new JSONObject(json).getJSONObject("data").getJSONObject("categoryPageCollection");

      JSONArray items = obj.optJSONArray("items");

      if (items == null || items.isEmpty()) {
        break;
      }

      for (int i = 0; i < items.length(); i++) {
        JSONObject item = items.getJSONObject(i);
        String id = item.getJSONObject("sys").getString("id");
        ids.add(id);
      }

      // Pagination: If less than PAGE_SIZE returned, no more pages left
      if (items.length() < PAGE_SIZE) {
        break;
      }

      skip += PAGE_SIZE;
    }

    return ids;
  }

  /**
   * Fallback recovery method for {@link #queryProductPageWithProductId(String, String)} when all
   * retry attempts fail.
   *
   * <p>This method handles known exceptions such as {@link RateLimitExceededException} and wraps
   * all other errors in a {@link BusinessException} with appropriate error codes and messages.
   *
   * @param e the exception that caused the retry to fail
   * @param productId the product ID originally used in the query
   * @param tenant the tenant in whose context the query was performed
   * @return never returns normally — always throws a {@link BusinessException}
   * @throws BusinessException wrapping the original failure reason
   */
  @Recover
  public ContentfulProductPageEntry recoverQueryProductPageWithProductId(
      Exception e, String productId, String tenant) {
    if (e instanceof RateLimitExceededException) {
      log.error("Failed to query product page with productId");
      throw new BusinessException(
          ErrorCode.TOO_MANY_REQUESTS,
          "Failed to query product page after retries: "
              + e.getMessage()
              + " ProductId: "
              + productId
              + ", Tenant: "
              + tenant);

    } else if (e instanceof BusinessException) {
      throw (BusinessException) e;
    } else {
      log.error(
          "Unexpected error while querying product page - Tenant: {}, ProductId: {}, Error: {}",
          tenant,
          productId,
          e.getMessage(),
          e);
      throw new BusinessException(
          ErrorCode.SERVER_ERROR,
          "Unexpected error during contentful entry creation: "
              + e.getMessage()
              + " ProductId: "
              + productId
              + ", Tenant: "
              + tenant);
    }
  }

  /**
   * Applies a JSON Patch to a Contentful entry and publishes the updated entry.
   *
   * <p>This method first performs a patch operation on the specified {@link ContentfulEntry} using
   * the provided JSON Patch operations, and then publishes the entry using the incremented version
   * number.
   *
   * @param entry the Contentful entry to be patched and published
   * @param patchOps a {@link com.fasterxml.jackson.databind.node.ArrayNode} representing JSON Patch
   *     operations
   * @param tenant the tenant in which the entry resides
   */
  public void patchAndPublishContentfulEntry(
      ContentfulEntry entry, ArrayNode patchOps, String tenant) {
    int currentVersion = entry.getVersion();
    patchContentfulEntry(entry.getId(), patchOps, entry.getContentTypeId(), currentVersion, tenant);
    publishEntry(entry.getId(), currentVersion + 1, tenant);
  }

  /**
   * Creates a new Contentful entry based on the provided draft and tenant context.
   *
   * <p>This method sends a request to the Contentful API to create an entry of the specified type
   * using the values from {@link ContentfulEntryDraft}. If a {@link RateLimitExceededException} is
   * thrown during the request or the server responds with HTTP 429 (Too Many Requests), the method
   * is retried up to 5 times with exponential backoff (1s → 2s → 4s, max 16s).
   *
   * @param draft the {@link ContentfulEntryDraft} object containing entry type and fields
   * @param tenant the tenant under which the entry should be created
   * @return the {@link ContentfulEntry} object returned by the Contentful service
   * @throws RateLimitExceededException if rate limits are exceeded and retries fail
   * @throws BusinessException if other errors occur during entry creation
   */
  @Retryable(
      retryFor = {RateLimitExceededException.class},
      maxAttempts = 5,
      backoff = @Backoff(delay = 1000, multiplier = 2, maxDelay = 16000))
  @SneakyThrows
  public ContentfulEntry createEntry(ContentfulEntryDraft draft, String tenant) {
    Response<ContentfulEntry> response =
        contentfulClient.createEntry(tenant, draft.getEntryType(), draft).execute();
    if (response.code() == HttpStatus.TOO_MANY_REQUESTS.value()) {
      throw new RateLimitExceededException(
          "Failed to create entry. Contentful Rate Limit Exceeded");
    }
    responseCodeHandler.throwErrorIfResponseNotOk(
        response, CONTENTFUL_SERVICE, "Failed to create Entry into contentful.");
    return response.body();
  }

  /**
   * Recovery method for {@link #createEntry(ContentfulEntryDraft, String)} triggered after all
   * retries fail.
   *
   * <p>Handles specific retry-related exceptions like {@link RateLimitExceededException} by
   * throwing a {@link BusinessException} with {@code TOO_MANY_REQUESTS} error code. Unexpected
   * exceptions are also wrapped and rethrown as {@link BusinessException} with a {@code
   * SERVER_ERROR} code.
   *
   * @param e the exception that caused the failure
   * @param draft the {@link ContentfulEntryDraft} that was being created
   * @param tenant the tenant context in which the entry creation was attempted
   * @return never returns normally — always throws a {@link BusinessException}
   * @throws BusinessException indicating the root cause of the failure
   */
  @Recover
  public ContentfulEntry recoverCreateEntry(
      Exception e, ContentfulEntryDraft draft, String tenant) {
    if (e instanceof RateLimitExceededException) {
      log.error("Failed to create entry after retries");
      throw new BusinessException(
          ErrorCode.TOO_MANY_REQUESTS,
          "Failed to create entry after retries: "
              + e.getMessage()
              + " ContentfulEntryDraft: "
              + draft
              + ", Tenant: "
              + tenant);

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
          ErrorCode.SERVER_ERROR,
          "Unexpected error during contentful entry creation: "
              + e.getMessage()
              + " ContentfulEntryDraft: "
              + draft
              + ", Tenant: "
              + tenant);
    }
  }

  /**
   * Creates a new Contentful entry with a custom entry ID using the provided draft and tenant
   * information.
   *
   * <p>This method sends a request to the Contentful API to create an entry with the specified ID.
   * The entry is created based on the {@link ContentfulEntryDraft} and is scoped to the provided
   * tenant.
   *
   * <p>If all retries are exhausted, the {@link #recoverCreateEntryWithCustomEntryId(Exception,
   * ContentfulEntryDraft, String)} method is invoked to handle the failure.
   *
   * @param entryId the custom ID to be assigned to the new Contentful entry
   * @param draft the {@link ContentfulEntryDraft} containing entry type and data fields
   * @param tenant the tenant under which the entry should be created
   * @return the {@link ContentfulEntry} returned by the Contentful service upon successful creation
   * @throws RateLimitExceededException if rate limits are exceeded after retries
   * @throws BusinessException if any other error occurs during creation
   */
  @Retryable(
      retryFor = {RateLimitExceededException.class},
      maxAttempts = 5,
      backoff = @Backoff(delay = 1000, multiplier = 2, maxDelay = 16000))
  @SneakyThrows
  public ContentfulEntry createEntryWithCustomEntryId(
      String entryId, ContentfulEntryDraft draft, String tenant) {
    Response<ContentfulEntry> response =
        contentfulClient
            .createEntryWithCustomEntryId(entryId, tenant, draft.getEntryType(), draft)
            .execute();
    if (response.code() == HttpStatus.TOO_MANY_REQUESTS.value()) {
      throw new RateLimitExceededException(
          "Failed to create entry with custom entry id. Contentful rate limit exceeded");
    }
    responseCodeHandler.throwErrorIfResponseNotOk(
        response,
        CONTENTFUL_SERVICE,
        "Failed to create Entry with ID: " + entryId + " into contentful. ");
    return response.body();
  }

  /**
   * Recovery method for {@link #createEntryWithCustomEntryId(String, ContentfulEntryDraft, String)}
   * invoked after all retry attempts fail.
   *
   * <p>If the failure is caused by a {@link RateLimitExceededException}, a {@link
   * BusinessException} with {@code TOO_MANY_REQUESTS} is thrown. Any other unexpected exception is
   * wrapped in a {@link BusinessException} with {@code SERVER_ERROR}.
   *
   * @param e the exception that caused the retry to fail
   * @param draft the draft of the entry that was attempted to be created
   * @param tenant the tenant context for the entry creation
   * @return never returns normally — always throws a {@link BusinessException}
   * @throws BusinessException indicating the root cause of failure
   */
  @Recover
  public ContentfulEntry recoverCreateEntryWithCustomEntryId(
      Exception e, ContentfulEntryDraft draft, String tenant) {
    if (e instanceof RateLimitExceededException) {
      log.error("Failed to create entry with custom entry id");
      throw new BusinessException(
          ErrorCode.TOO_MANY_REQUESTS,
          "Failed to create entry with custom entry id: "
              + e.getMessage()
              + " ContentfulEntryDraft: "
              + draft
              + ", Tenant: "
              + tenant);

    } else if (e instanceof BusinessException) {
      throw (BusinessException) e;
    } else {
      log.error(
          "Unexpected error creating entry with custom entry id - Tenant: {}, Draft: {}, Error: {}",
          tenant,
          draft,
          e.getMessage(),
          e);
      throw new BusinessException(
          ErrorCode.SERVER_ERROR,
          "Unexpected error during contentful entry creation: "
              + e.getMessage()
              + " ContentfulEntryDraft: "
              + draft
              + ", Tenant: "
              + tenant);
    }
  }

  /**
   * Fetches a {@link ContentfulEntry} from the Contentful service by its entry ID and tenant.
   *
   * <p>This method performs a direct GET call to the Contentful API. If the entry is not found
   * (HTTP 404), it logs a warning and returns {@code null}. If a rate limit error occurs (HTTP
   * 429), a {@link RateLimitExceededException} is thrown to trigger a retry.
   *
   * <p>After all retries are exhausted, the {@link #recoverFetchEntry(Exception, String, String)}
   * method is invoked.
   *
   * @param entryId the ID of the Contentful entry to fetch
   * @param tenant the tenant identifier associated with the request
   * @return the {@link ContentfulEntry} if found; {@code null} if not found
   * @throws RateLimitExceededException if rate limits are exceeded after retries
   * @throws BusinessException if the Contentful service returns a non-200 status other than 404/429
   */
  @Retryable(
      retryFor = {RateLimitExceededException.class},
      maxAttempts = 5,
      backoff = @Backoff(delay = 1000, multiplier = 2, maxDelay = 16000))
  @SneakyThrows
  public ContentfulEntry fetchEntry(String entryId, String tenant) {
    Response<ContentfulEntry> response = contentfulClient.fetchEntry(entryId, tenant).execute();

    if (response.code() == HttpStatus.NOT_FOUND.value()) {
      log.warn("Entry {} not found in Contentful for tenant {}", entryId, tenant);
      return null;
    }

    if (response.code() == HttpStatus.TOO_MANY_REQUESTS.value()) {
      throw new RateLimitExceededException("Failed to fetch entry. Contentful rate limit exceeded");
    }

    responseCodeHandler.throwErrorIfResponseNotOk(
        response,
        CONTENTFUL_SERVICE,
        "Failed to fetch entry with ID: " + entryId + " Entry not Found in Contentful.");
    return response.body();
  }

  /**
   * Recovery method for {@link #fetchEntry(String, String)} called after all retry attempts fail.
   *
   * <p>If the exception is a {@link RateLimitExceededException}, a {@link BusinessException} with
   * {@code TOO_MANY_REQUESTS} is thrown. Other unexpected exceptions are wrapped in a {@link
   * BusinessException} with {@code SERVER_ERROR}.
   *
   * @param e the exception that caused retries to fail
   * @param entryId the ID of the Contentful entry that was being fetched
   * @param tenant the tenant context in which the entry fetch was attempted
   * @return never returns normally — always throws a {@link BusinessException}
   * @throws BusinessException indicating the cause of failure
   */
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
          ErrorCode.SERVER_ERROR,
          "Unexpected error fetching entry: "
              + e.getMessage()
              + " Entry Id: "
              + entryId
              + ", Tenant: "
              + tenant);
    }
  }

  /**
   * Publishes a Contentful entry using its entry ID and version, with built-in retry mechanisms for
   * handling version conflicts and rate limit exceptions.
   *
   * <p>This method performs the following retry strategies:
   *
   * <ul>
   *   <li>Retries up to 3 times if a {@code 409 Conflict} response is received due to a version
   *       mismatch. In each retry, the version is incremented by 1.
   *   <li>Retries up to 5 times if a {@code 429 Too Many Requests} response is received (rate
   *       limiting), with exponential backoff starting at 1 second (1s, 2s, 4s, 8s, 16s).
   * </ul>
   *
   * <p>If all retries are exhausted and the entry still cannot be published, a {@link
   * BusinessException} is thrown with an appropriate {@link ErrorCode}.
   *
   * @param entryId the ID of the Contentful entry to publish
   * @param version the current version of the entry; it is incremented if a version conflict occurs
   * @param tenant the tenant identifier used for multi-tenancy in Contentful
   * @throws BusinessException if publishing fails due to repeated rate limits, version mismatches,
   *     or other unrecoverable Contentful API errors
   */
  @SneakyThrows
  public void publishEntry(String entryId, Integer version, String tenant) {
    int versionAttempt = 0;
    int rateLimitAttempt = 0;
    long retryDelay = 1000;
    while (versionAttempt < 3) {
      Response<ResponseBody> response =
          contentfulClient.publishEntry(entryId, tenant, version).execute();

      if (response.isSuccessful()) {
        return;
      }

      if (response.code() == HttpStatus.CONFLICT.value() && isVersionMismatchError(response)) {
        versionAttempt++;
        version++;
        continue;
      }

      if (response.code() == HttpStatus.TOO_MANY_REQUESTS.value()) {
        if (rateLimitAttempt >= 5) {
          throw new BusinessException(
              ErrorCode.TOO_MANY_REQUESTS,
              "Failed after 5 rate limit retries for entry: " + entryId);
        }
        // Exponential backoff: 1s, 2s, 4s, 8s, 16s
        Thread.sleep(retryDelay);
        retryDelay *= 2;
        rateLimitAttempt++;
        continue;
      }

      responseCodeHandler.throwErrorIfResponseNotOk(
          response, CONTENTFUL_SERVICE, "Failed to publish entry into Contentful.");
    }
  }

  /**
   * Publishes multiple Contentful entries in bulk for the specified tenant.
   *
   * <p>This method prepares a bulk publish request using the provided list of items and submits it
   * to the Contentful API.
   *
   * <p>If the retry attempts are exhausted, the recovery method {@link
   * #recoverBulkPublishEntries(Exception, List, String)} is invoked.
   *
   * @param items the list of {@link BulkPublishRequest.Item} objects to be published
   * @param tenant the tenant context for which the entries are being published
   * @throws RateLimitExceededException if the Contentful rate limit is exceeded
   * @throws BusinessException if the request fails due to a client/server error
   */
  @Retryable(
      retryFor = {RateLimitExceededException.class},
      maxAttempts = 5,
      backoff = @Backoff(delay = 1000, multiplier = 2, maxDelay = 16000))
  @SneakyThrows
  public void bulkPublishEntries(List<BulkPublishRequest.Item> items, String tenant) {
    if (items.isEmpty()) return;

    BulkPublishRequest request = new BulkPublishRequest();
    BulkPublishRequest.Entities entities = new BulkPublishRequest.Entities();
    entities.setItems(items);
    request.setEntities(entities);

    Response<ResponseBody> response = contentfulClient.bulkPublish(tenant, request).execute();
    if (response.code() == HttpStatus.TOO_MANY_REQUESTS.value()) {
      throw new RateLimitExceededException(
          "Failed to bulk publish entries. Contentful rate limit exceeded");
    }
    responseCodeHandler.throwErrorIfResponseNotOk(
        response, CONTENTFUL_SERVICE, "Failed To publish Bulk entry into contentful.");
  }

  /**
   * Recovery method for {@link #bulkPublishEntries(List, String)} triggered when all retry attempts
   * fail.
   *
   * <p>This method inspects the cause of failure and throws a corresponding {@link
   * BusinessException}.
   *
   * @param e the exception that caused the retry mechanism to fail
   * @param items the list of {@link BulkPublishRequest.Item} attempted to be published
   * @param tenant the tenant context under which the bulk publish was attempted
   * @throws BusinessException indicating the root cause of the failure
   */
  @Recover
  public void recoverBulkPublishEntries(
      Exception e, List<BulkPublishRequest.Item> items, String tenant) {
    if (e instanceof RateLimitExceededException) {
      log.error("Failed to bulk publish after retries");
      throw new BusinessException(
          ErrorCode.TOO_MANY_REQUESTS,
          "Failed to bulk publish after retries: "
              + e.getMessage()
              + " Items: "
              + items
              + ", Tenant: "
              + tenant);

    } else if (e instanceof BusinessException) {
      throw (BusinessException) e;
    } else {
      log.error(
          "Unexpected error while bulk publishing - Tenant: {}, Items: {}, Error: {}",
          tenant,
          items,
          e.getMessage(),
          e);
      throw new BusinessException(
          ErrorCode.SERVER_ERROR,
          "Unexpected error while bulk publishing entries: "
              + e.getMessage()
              + " Items: "
              + items
              + ", Tenant: "
              + tenant);
    }
  }

  /**
   * Unpublishes multiple Contentful entries in bulk for the specified tenant.
   *
   * <p>Contentful has a limit of 200 entries per bulk operation, so the input list is split into
   * smaller chunks (maximum of 200 items per request). Each chunk is processed sequentially, and a
   * 2-second pause is introduced between requests to reduce the chance of triggering Contentful's
   * rate limits.
   *
   * <p>If any API call fails, this method will throw an exception using the response code handler.
   *
   * @param items the list of {@link BulkUnpublishRequest.Item} objects to be unpublished
   * @param tenant the tenant context under which the entries are being unpublished
   * @throws BusinessException if the request fails due to a client/server error as determined by
   *     {@code responseCodeHandler}
   */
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
          response, CONTENTFUL_SERVICE, "Failed To unpublish Bulk entry into contentful");
    }
  }

  /**
   * Applies a JSON Patch to a Contentful entry using the specified entry ID, version, and patch
   * operations.
   *
   * <p>This method includes built-in retry logic for handling:
   *
   * <ul>
   *   <li><b>Version mismatches (HTTP 409)</b>: Retries up to 3 times, incrementing the version on
   *       each attempt.
   *   <li><b>Rate limit errors (HTTP 429)</b>: Retries up to 5 times using exponential backoff (1s,
   *       2s, 4s, 8s, 16s) between attempts.
   * </ul>
   *
   * <p>If all retries are exhausted due to version conflicts or rate limits, a {@link
   * BusinessException} is thrown.
   *
   * @param entryId the ID of the Contentful entry to patch
   * @param patchOps the JSON Patch operations to apply (as a Jackson {@link ArrayNode})
   * @param contentType the Contentful content type of the entry
   * @param version the current version of the entry, incremented if version mismatch occurs
   * @param tenant the tenant identifier for multi-tenancy support
   * @throws BusinessException if the patch operation fails due to unrecoverable errors or exceeds
   *     retry limits
   */
  @SneakyThrows
  public void patchContentfulEntry(
      String entryId, ArrayNode patchOps, String contentType, int version, String tenant) {
    int versionAttempt = 0;
    int rateLimitAttempt = 0;
    long retryDelay = 1000;
    RequestBody patchBody =
        RequestBody.create(patchOps.toString(), MediaType.get("application/json-patch+json"));

    while (versionAttempt < 3) {
      Response<ResponseBody> response =
          contentfulClient.patchEntry(entryId, tenant, contentType, version, patchBody).execute();

      if (response.isSuccessful()) {
        return;
      }

      if (response.code() == HttpStatus.CONFLICT.value() && isVersionMismatchError(response)) {
        versionAttempt++;
        version++;
        continue;
      }

      if (response.code() == HttpStatus.TOO_MANY_REQUESTS.value()) {
        if (rateLimitAttempt >= 5) {
          throw new BusinessException(
              ErrorCode.TOO_MANY_REQUESTS,
              "Failed to patch contentful entry after 5 retries: " + entryId);
        }
        // Exponential backoff: 1s, 2s, 4s, 8s, 16s
        Thread.sleep(retryDelay);
        retryDelay *= 2;
        rateLimitAttempt++;
        continue;
      }

      responseCodeHandler.throwErrorIfResponseNotOk(
          response, CONTENTFUL_SERVICE, "Failed to patch Contentful Entry.");
    }
  }

  /**
   * Retrieves the most recent {@link ContentfulProductEntry} from Contentful using a given product
   * key.
   *
   * <p>This method queries Contentful for a product entry with the specified {@code productKey},
   * sorted in descending order of {@code productVersion} and limited to one result (i.e., the
   * latest version).
   *
   * <p>If all retries fail due to rate limiting, the {@code recoverGetProductByProductKey} method
   * is invoked.
   *
   * @param productKey the product key used to query the product entry
   * @param tenant the tenant context for the operation
   * @return the latest {@link ContentfulProductEntry} matching the given product key, or {@code
   *     null} if not found
   * @throws BusinessException if a non-retryable or unexpected error occurs during retrieval
   */
  @Retryable(
      retryFor = {RateLimitExceededException.class},
      maxAttempts = 5,
      backoff = @Backoff(delay = 1000, multiplier = 2, maxDelay = 16000))
  @SneakyThrows
  public ContentfulProductEntry getProductByProductKey(String productKey, String tenant) {
    Map<String, Object> queryParams =
        new ContentfulQueryBuilder()
            .contentType(PRODUCT.getValue())
            .filterByField("productKey", productKey)
            .orderBy("productVersion", true) // Descending order
            .limit(1)
            .build();

    Response<ContentfulProductQuery> response =
        contentfulClient.queryContentful(tenant, queryParams).execute();

    if (response.code() == HttpStatus.TOO_MANY_REQUESTS.value()) {
      throw new RateLimitExceededException(
          "Failed to get product by product key. Contentful rate limit exceeded");
    }

    responseCodeHandler.throwErrorIfResponseNotOk(
        response, "Contentful", "Failed to get product by productKey: " + productKey);
    ContentfulProductQuery responseBody = response.body();

    if (responseBody == null || responseBody.getTotal() < 1 || responseBody.getItems().isEmpty()) {
      log.info("No product exist with productKey : {}", productKey);
      return null;
    }

    return responseBody.getItems().get(0);
  }

  /**
   * Recovery method invoked when all retry attempts to retrieve a product by product key fail.
   *
   * @param e the exception that caused retries to fail
   * @param productKey the product key used in the original retrieval request
   * @param tenant the tenant context for the operation
   * @return never returns normally; always throws a {@link BusinessException}
   * @throws BusinessException indicating the cause of failure
   */
  @Recover
  public ContentfulProductEntry recoverGetProductByProductKey(
      Exception e, String productKey, String tenant) {

    if (e instanceof RateLimitExceededException) {
      log.error("Failed to retrieve product by productKey after retries");
      throw new BusinessException(
          ErrorCode.TOO_MANY_REQUESTS,
          "Failed to retrieve product by productKey after retries: "
              + e.getMessage()
              + " ProductKey: "
              + productKey
              + ", Tenant: "
              + tenant);

    } else if (e instanceof BusinessException) {
      throw (BusinessException) e;

    } else {
      log.error(
          "Unexpected error while retrieving product from Contentful - Tenant: {}, ProductKey: {}, Error: {}",
          tenant,
          productKey,
          e.getMessage(),
          e);
      throw new BusinessException(
          ErrorCode.SERVER_ERROR,
          "Unexpected error while retrieving product from Contentful: "
              + e.getMessage()
              + " ProductKey: "
              + productKey
              + ", Tenant: "
              + tenant);
    }
  }

  /**
   * Retrieves all {@link ContentfulProductEntry} entries from Contentful that match the specified
   * product key.
   *
   * <p>This method queries Contentful using the provided {@code productKey} under the "product"
   * content type. It returns all matching versions of the product, if any. If no entries are found,
   * the method returns {@code null}.
   *
   * <p>If all retries fail, the {@code recoverGetAllProductsByProductKey} recovery method is
   * triggered.
   *
   * @param productKey the product key used to query the product entries
   * @param tenant the tenant context for the operation
   * @return a list of matching {@link ContentfulProductEntry} objects, or {@code null} if none
   *     found
   * @throws BusinessException if a non-retryable or unexpected error occurs during retrieval
   */
  @Retryable(
      retryFor = {RateLimitExceededException.class},
      maxAttempts = 5,
      backoff = @Backoff(delay = 1000, multiplier = 2, maxDelay = 16000))
  @SneakyThrows
  public List<ContentfulProductEntry> getAllProductsByProductKey(String productKey, String tenant) {
    Map<String, Object> queryParams =
        new ContentfulQueryBuilder()
            .contentType(PRODUCT.getValue())
            .filterByField("productKey", productKey)
            .build();

    Response<ContentfulProductQuery> response =
        contentfulClient.queryContentful(tenant, queryParams).execute();

    if (response.code() == HttpStatus.TOO_MANY_REQUESTS.value()) {
      throw new RateLimitExceededException(
          "Failed to get all products product key. Contentful rate limit exceeded");
    }

    responseCodeHandler.throwErrorIfResponseNotOk(
        response, "Contentful", "Failed to get all products of ProductKey: " + productKey);
    ContentfulProductQuery responseBody = response.body();

    if (responseBody == null || responseBody.getTotal() < 1 || responseBody.getItems().isEmpty()) {
      log.info("No product exist with productKey : {}", productKey);
      return null;
    }

    return responseBody.getItems();
  }

  /**
   * Recovery method invoked when all retry attempts to fetch all products by product key fail.
   *
   * @param e the exception that caused the retries to fail
   * @param productKey the product key used in the original retrieval request
   * @param tenant the tenant context for the operation
   * @return never returns normally; always throws a {@link BusinessException}
   * @throws BusinessException indicating the cause of the failure
   */
  @Recover
  public List<ContentfulProductEntry> recoverGetAllProductsByProductKey(
      Exception e, String productKey, String tenant) {

    if (e instanceof RateLimitExceededException) {
      log.error("Failed to retrieve all products by productKey after retries");
      throw new BusinessException(
          ErrorCode.TOO_MANY_REQUESTS,
          "Failed to retrieve all products by productKey after retries: "
              + e.getMessage()
              + " ProductKey: "
              + productKey
              + ", Tenant: "
              + tenant);

    } else if (e instanceof BusinessException) {
      throw (BusinessException) e;

    } else {
      log.error(
          "Unexpected error while retrieving all products from Contentful - Tenant: {}, ProductKey: {}, Error: {}",
          tenant,
          productKey,
          e.getMessage(),
          e);
      throw new BusinessException(
          ErrorCode.SERVER_ERROR,
          "Unexpected error while retrieving all products from Contentful: "
              + e.getMessage()
              + " ProductKey: "
              + productKey
              + ", Tenant: "
              + tenant);
    }
  }

  /**
   * Retrieves the latest {@link ContentfulProductEntry} from Contentful that matches the specified
   * variant key.
   *
   * <p>This method retrieves product from contentful using the provided {@code variantKey}, ordered
   * by {@code productVersion} in descending order and limited to the latest version.
   *
   * <p>If all retries fail, the {@code recoverGetProductByVariantKey} recovery method is invoked.
   *
   * @param variantKey the variant key used to query the product entry
   * @param tenant the tenant context for the operation
   * @return the latest matching {@link ContentfulProductEntry}, or {@code null} if not found
   * @throws BusinessException if a non-retryable or unexpected error occurs during retrieval
   */
  @Retryable(
      retryFor = {RateLimitExceededException.class},
      maxAttempts = 5,
      backoff = @Backoff(delay = 1000, multiplier = 2, maxDelay = 16000))
  @SneakyThrows
  public ContentfulProductEntry getProductByVariantKey(String variantKey, String tenant) {
    Map<String, Object> queryParams =
        new ContentfulQueryBuilder()
            .contentType(PRODUCT.getValue())
            .filterByField("variantKey", variantKey)
            .orderBy("productVersion", true) // Descending order
            .limit(1)
            .build();

    Response<ContentfulProductQuery> response =
        contentfulClient.queryContentful(tenant, queryParams).execute();

    if (response.code() == HttpStatus.TOO_MANY_REQUESTS.value()) {
      throw new RateLimitExceededException(
          "Failed to get product by variant key. Contentful rate limit exceeded");
    }

    responseCodeHandler.throwErrorIfResponseNotOk(
        response, "Contentful", "Failed to get product by VariantKey: " + variantKey);
    ContentfulProductQuery responseBody = response.body();

    if (responseBody == null || responseBody.getTotal() < 1 || responseBody.getItems().isEmpty()) {
      log.info("No product exist with variantKey: {}", variantKey);
      return null;
    }

    return responseBody.getItems().get(0);
  }

  /**
   * Recovery method invoked when all retry attempts to fetch a product by variant key fail.
   *
   * @param e the exception that triggered the recovery
   * @param variantKey the variant key used in the original retrieval request
   * @param tenant the tenant context for the operation
   * @return never returns normally; always throws a {@link BusinessException}
   * @throws BusinessException indicating the cause of the failure
   */
  @Recover
  public ContentfulProductEntry recoverGetProductByVariantKey(
      Exception e, String variantKey, String tenant) {

    if (e instanceof RateLimitExceededException) {
      log.error("Failed to retrieve product by variantKey after retries");
      throw new BusinessException(
          ErrorCode.TOO_MANY_REQUESTS,
          "Failed to retrieve product by variantKey after retries: "
              + e.getMessage()
              + " VariantKey: "
              + variantKey
              + ", Tenant: "
              + tenant);

    } else if (e instanceof BusinessException) {
      throw (BusinessException) e;

    } else {
      log.error(
          "Unexpected error while retrieving product from Contentful - Tenant: {}, VariantKey: {}, Error: {}",
          tenant,
          variantKey,
          e.getMessage(),
          e);
      throw new BusinessException(
          ErrorCode.SERVER_ERROR,
          "Unexpected error while retrieving product from Contentful: "
              + e.getMessage()
              + " VariantKey: "
              + variantKey
              + ", Tenant: "
              + tenant);
    }
  }

  /**
   * Unpublishes and deletes a Contentful entry by its ID and version.
   *
   * <p>This method first attempts to unpublish the entry using the provided {@code entryId} and
   * {@code version}, then deletes the entry. If all retries fail, the {@link
   * #recoverUnpublishAndDeleteEntryByEntryId(Exception, String, Integer, String)} method is
   * invoked.
   *
   * @param entryId the ID of the entry to unpublish and delete
   * @param version the version of the entry required for unpublishing
   * @param tenant the tenant context in which the operation is executed
   * @throws BusinessException if a non-retryable or unexpected error occurs during the process
   */
  @Retryable(
      retryFor = {RateLimitExceededException.class},
      maxAttempts = 5,
      backoff = @Backoff(delay = 1000, multiplier = 2, maxDelay = 16000))
  @SneakyThrows
  public void unpublishAndDeleteEntryByEntryId(String entryId, Integer version, String tenant) {
    // Unpublish entry
    contentfulClient.unpublishEntry(entryId, tenant, version).execute();

    Response<ContentfulEntry> response = contentfulClient.deleteEntry(entryId, tenant).execute();

    if (response.code() == HttpStatus.TOO_MANY_REQUESTS.value()) {
      throw new RateLimitExceededException(
          "Failed to unpublish and delete entry by entry id. Contentful rate limit exceeded");
    }

    responseCodeHandler.throwErrorIfResponseNotOk(
        response, "Contentful", "Failed to unpublish and delete entry by EntryId: " + entryId);
  }

  /**
   * Recovery method invoked when retries for unpublishing and deleting a Contentful entry fail.
   *
   * @param e the exception that triggered the recovery
   * @param entryId the ID of the entry that was being unpublished and deleted
   * @param version the version used during unpublishing
   * @param tenant the tenant context in which the operation was attempted
   * @throws BusinessException with appropriate error codes depending on the nature of the failure
   */
  @Recover
  public void recoverUnpublishAndDeleteEntryByEntryId(
      Exception e, String entryId, Integer version, String tenant) {

    if (e instanceof RateLimitExceededException) {
      log.error(
          "Failed to unpublish and delete entry after retries - EntryId: {}, Tenant: {}",
          entryId,
          tenant);
      throw new BusinessException(
          ErrorCode.TOO_MANY_REQUESTS,
          "Failed to unpublish and delete entry after retries: "
              + e.getMessage()
              + " EntryId: "
              + entryId
              + " Version: "
              + version
              + ", Tenant: "
              + tenant);

    } else if (e instanceof BusinessException) {
      throw (BusinessException) e;

    } else {
      log.error(
          "Unexpected error while unpublishing and deleting entry - Tenant: {}, EntryId: {}, Version: {}, Error: {}",
          tenant,
          entryId,
          version,
          e.getMessage(),
          e);
      throw new BusinessException(
          ErrorCode.SERVER_ERROR,
          "Unexpected error while unpublishing and deleting entry: "
              + e.getMessage()
              + " EntryId: "
              + entryId
              + " Version: "
              + version
              + ", Tenant: "
              + tenant);
    }
  }

  /**
   * Deletes a Contentful entry by its ID for the specified tenant.
   *
   * <p>This method calls the Contentful API to delete the entry. If the request is rate-limited
   * (HTTP 429). On exhausting all retries, {@link #recoverDeleteEntryByEntryId(Exception, String,
   * String)} is invoked.
   *
   * @param entryId the ID of the Contentful entry to delete
   * @param tenant the tenant context (used to determine the space/environment in Contentful)
   * @throws BusinessException if an unexpected or non-retryable error occurs
   */
  @Retryable(
      retryFor = {RateLimitExceededException.class},
      maxAttempts = 5,
      backoff = @Backoff(delay = 1000, multiplier = 2, maxDelay = 16000))
  @SneakyThrows
  public void deleteEntryByEntryId(String entryId, String tenant) {

    Response<ContentfulEntry> response = contentfulClient.deleteEntry(entryId, tenant).execute();

    if (response.code() == HttpStatus.TOO_MANY_REQUESTS.value()) {
      throw new RateLimitExceededException(
          "Failed to delete entry by entry id. Contentful rate limit exceeded");
    }

    responseCodeHandler.throwErrorIfResponseNotOk(
        response, "Contentful", "Failed to delete entry by EntryId: " + entryId);
  }

  /**
   * Recovery method triggered after retry attempts to delete a Contentful entry are exhausted.
   *
   * @param e the exception that caused the final failure
   * @param entryId the ID of the Contentful entry that failed to be deleted
   * @param tenant the tenant for which the deletion was attempted
   * @throws BusinessException containing an appropriate error code and message
   */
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
          e);
      throw new BusinessException(
          ErrorCode.SERVER_ERROR,
          "Unexpected error deleting entry: " + entryId + ", Tenant: " + tenant);
    }
  }

  /**
   * Builds a GraphQL query string to retrieve details for a specific Product Page entry in
   * Contentful.
   *
   * <p>The generated query fetches the following fields for the given entry ID:
   *
   * <ul>
   *   <li>{@code name} (as {@code displayName})
   *   <li>{@code alias} (as {@code path})
   *   <li>{@code searchableImage.url} (as {@code image})
   *   <li>{@code product.productKey}
   *   <li>SEO fields: {@code seoRobots}, {@code seoDescription}
   *   <li>{@code searchableDescription.json} (as {@code description})
   *   <li>First item from {@code calloutBadgesCollection}, including fields like {@code name},
   *       {@code badgeText}, etc.
   * </ul>
   *
   * The locale is hardcoded to {@code en-GB}.
   *
   * @param entryId the Contentful entry ID of the Product Page
   * @return a String containing the GraphQL query
   */
  private String buildProductPageQuery(String entryId) {
    return "query {\n"
        + "  ProductPage: productPage(id: \""
        + entryId
        + "\", locale: \"en-GB\") {\n"
        + "    displayName: name\n"
        + "  searchable: enableSearch\n"
        + "  contentfulMetadata { tags { id } } \n"
        + "seo { seoRobots seoDescription } "
        + "    product {\n"
        + "      productKey\n"
        + "      popularityIndex\n"
        + "      attributesCollection {\n"
        + "        attribute: items{\n"
        + "    sys { id }\n"
        + "    attributeId: sys { id }\n"
        + "          attributeName\n"
        + "          attributeAlias\n"
        + "          attributeValuesCollection {\n"
        + "            attributeValue : items{\n"
        + "        sys { id }\n"
        + "        attributeValueId: sys { id }\n"
        + "              attributeValueName\n"
        + "              attributeValueAlias\n"
        + "            }\n"
        + "          }\n"
        + "        }\n"
        + "      }\n"
        + "    }\n"
        + "    searchableContent {\n"
        + "      searchableImage {\n"
        + "        url\n"
        + "      }\n"
        + "      path : slug\n"
        + "      searchableAlias\n"
        + "      searchableQuantityPerMinimumPrice\n"
        + "      searchableMinimumPrice\n"
        + "      searchableFromUnitPrice\n"
        + "      searchableToUnitPrice\n"
        + "      searchableDescription\n"
        + "      {json}\n"
        + "      callout: calloutBadgesCollection(limit: 1) {\n"
        + "        items {\n"
        + "          name\n"
        + "          badgeText\n"
        + "          badgePromotionStartDate\n"
        + "          badgePromotionEndDate\n"
        + "          badgeColorVariant\n"
        + "        }\n"
        + "      }\n"
        + "    }\n"
        + "  }\n"
        + "}\n";
  }

  /**
   * Builds a GraphQL query string to retrieve details for a specific Category Page entry in
   * Contentful.
   *
   * <p>The generated query fetches the following fields for the given entry ID:
   *
   * <ul>
   *   <li>{@code name} (as {@code displayName})
   *   <li>{@code alias} (as {@code path})
   *   <li>{@code searchableImage.url} (as {@code image})
   *   <li>{@code product.productKey}
   *   <li>SEO fields: {@code seoRobots}, {@code seoDescription}
   *   <li>{@code searchableDescription.json} (as {@code description})
   *   <li>First item from {@code calloutBadgesCollection}, including fields like {@code name},
   *       {@code badgeText}, etc.
   * </ul>
   *
   * The locale is hardcoded to {@code en-GB}.
   *
   * @param entryId the Contentful entry ID of the Product Page
   * @return a String containing the GraphQL query
   */
  private String buildCategoryPageQuery(String entryId) {
    return "query {\n"
        + "  CategoryPage: categoryPage(id: \""
        + entryId
        + "\", locale: \"en-GB\") {\n"
        + "    displayName: name\n"
        + "    contentfulMetadata {\n"
        + "      tags {\n"
        + "        id\n"
        + "      }\n"
        + "    }\n"
        + "    searchableContent {\n"
        + "      searchableImage {\n"
        + "        url\n"
        + "      }\n"
        + "      path : slug\n"
        + "      searchableAlias\n"
        + "      searchableQuantityPerMinimumPrice\n"
        + "      searchableMinimumPrice\n"
        + "      searchableFromUnitPrice\n"
        + "      searchableToUnitPrice\n"
        + "      searchableDescription\n"
        + "      {json}\n"
        + "      callout: calloutBadgesCollection(limit: 1) {\n"
        + "        items {\n"
        + "          name\n"
        + "          badgeText\n"
        + "          badgePromotionStartDate\n"
        + "          badgePromotionEndDate\n"
        + "          badgeColorVariant\n"
        + "        }\n"
        + "      }\n"
        + "    }\n"
        + "  }\n"
        + "}\n";
  }

  /**
   * Builds a GraphQL query string to retrieve detailed information for a specific Product entry in
   * Contentful.
   *
   * <p>The query fetches the following fields for the given entry ID:
   *
   * <ul>
   *   <li>{@code productName}
   *   <li>{@code attributesCollection}, which includes:
   *       <ul>
   *         <li>{@code attributeName}
   *         <li>{@code attributeValuesCollection} with each value's {@code attributeValueName}
   *       </ul>
   * </ul>
   *
   * The locale is hardcoded to {@code en-GB}.
   *
   * @param entryId the Contentful entry ID of the Product
   * @return a String containing the GraphQL query
   */
  private String buildProductQuery(String entryId) {
    return "query { product: product(id: \""
        + entryId
        + "\", locale: \"en-GB\") { "
        + "productName: productName "
        + "productKey: productKey "
        + "variantKey: variantKey "
        + "variantId: variantId "
        + "productVersion: productVersion "
        + "attributesCollection {\n"
        + "      attribute: items {\n"
        + "    sys { id }\n"
        + "    attributeId: sys { id }\n"
        + "        attributeName\n"
        + "        attributeValuesCollection {\n"
        + "          attributeValue: items {\n"
        + "        sys { id }\n"
        + "        attributeValueId: sys { id }\n"
        + "            attributeValueName\n"
        + "          }\n"
        + "        }\n"
        + "        attributeGroupsCollection {\n"
        + "attributeGroups :"
        + "          items {\n"
        + "            sys {\n"
        + "              id\n"
        + "            }\n"
        + "        attributeAudienceId: sys { id }\n"
        + "            audienceName\n"
        + "          }\n"
        + "        }"
        + "      }\n"
        + "    }\n"
        + "  }\n"
        + "}";
  }

  /**
   * Determines whether the provided HTTP response indicates a version mismatch error returned by
   * Contentful.
   *
   * <p>This method checks the error body of the response for the presence of the {@code
   * "id":"VersionMismatch"} identifier.
   *
   * @param response the HTTP response from Contentful
   * @return {@code true} if the error indicates a version mismatch, {@code false} otherwise
   * @throws IOException if reading the error body fails
   */
  private boolean isVersionMismatchError(Response<ResponseBody> response) throws IOException {
    if (response.errorBody() != null) {
      String errorBody = response.errorBody().string();
      return errorBody.contains("\"id\":\"VersionMismatch\"");
    }
    return false;
  }

  public void createProduct(
      String entryId,
      String productKey,
      String productVersion,
      String productName,
      CommercetoolsProductVariant productVariant,
      String tenant,
      boolean isRuleBased) {

    List<CMAResource> attributeLinks = new ArrayList<>();
    List<CommercetoolsProductAttribute> ppagAttributes = new ArrayList<>();

    // For each backbone attribute, create an Attribute entry and its Value entries
    for (CommercetoolsProductAttribute attr : productVariant.getAttributes()) {
      if (!isValidForSync(attr, isRuleBased)) {
        continue;
      }

      if (isPPAGAttribute(attr)) {
        ppagAttributes.add(attr);
        continue;
      }

      CMAEntry attrEntry = createNewAttribute(tenant, attr);
      attributeLinks.add(new CMALink(attrEntry));
    }

    if (!ppagAttributes.isEmpty()) {
      CMAEntry ppagEntry = createGroupedPPAGAttribute(tenant, ppagAttributes);
      attributeLinks.add(new CMALink(ppagEntry));
    }

    // Create the Product entry
    CMAEntry prodEntry = new CMAEntry().setId(entryId);
    populateProductFields(
        prodEntry, productKey, productName, productVersion, productVariant, attributeLinks);
    saveAndPublishNew(tenant, prodEntry, PRODUCT_CONTENT_TYPE);
    log.info("Successfully created and published product entry {}", entryId);
  }

  public void updateProduct(
      String entryId,
      String productKey,
      String productVersion,
      String productName,
      CommercetoolsProductVariant variant,
      String tenant,
      boolean isRuleBased,
      ContentfulProduct existing) {
    log.info("Updating product {} (version={}, key={})", entryId, productVersion, productKey);

    // 1) incoming attrs in commercetools order
    List<CommercetoolsProductAttribute> validIncomingAttrs =
        variant.getAttributes().stream().filter(attr -> isValidForSync(attr, isRuleBased)).toList();

    // 2) Separate PPAG vs normal attributes
    List<CommercetoolsProductAttribute> ppagAttrs = new ArrayList<>();
    List<CommercetoolsProductAttribute> normalAttrs = new ArrayList<>();
    for (CommercetoolsProductAttribute attr : validIncomingAttrs) {
      if (isPPAGAttribute(attr)) {
        ppagAttrs.add(attr);
      } else {
        normalAttrs.add(attr);
      }
    }

    // 3) Handle normal attributes
    // Build a name -> incomingAttr map but preserve the commercetools order (LinkedHashMap)
    Map<String, CommercetoolsProductAttribute> incomingAttrsByName = new LinkedHashMap<>();
    for (CommercetoolsProductAttribute attr : normalAttrs) {
      String name = null;
      if (attr.getLabel() != null) {
        name = attr.getLabel().get("en");
      }
      if (name == null) {
        log.warn(
            "Skipping incoming attribute with no English label (tenant={}, productKey={})",
            tenant,
            productKey);
        continue;
      }
      // keep first occurrence; log duplicates
      if (incomingAttrsByName.putIfAbsent(name, attr) != null) {
        log.warn(
            "Duplicate incoming attribute label '{}' — ignoring later occurrence (tenant={}, productKey={})",
            name,
            tenant,
            productKey);
      }
    }

    List<CMAResource> updatedAttributeLinks = new ArrayList<>();
    Set<String> processedIncomingNames = new HashSet<>();
    List<String> toDeleteIds = new ArrayList<>();

    // 1) Iterate existing Contentful attributes in their current order to sync normal ones:
    for (ContentfulProduct.ProductAttribute existingAttr : existing.getAttributes()) {
      String attrName = existingAttr.getAttributeName();
      CommercetoolsProductAttribute incomingAttr = incomingAttrsByName.get(attrName);

      if (incomingAttr != null) {
        // Attribute still exists in incoming -> maybe update values, preserve existing order
        if (hasValuesChanged(incomingAttr.getValue(), existingAttr.getAttributeValues())) {
          updateAttributeValues(
              tenant,
              existingAttr.getAttributeId(),
              incomingAttr.getValue(),
              existingAttr.getAttributeValues());
        }
        updatedAttributeLinks.add(createLink(existingAttr.getAttributeId()));
        processedIncomingNames.add(attrName);
      } else {
        // Attribute no longer present in commercetools.
        if ("PPAG Size".equals(existingAttr.getAttributeName()) && !ppagAttrs.isEmpty()) {
          continue;
        }
        // Only delete attributes the sync itself created; anything else was authored manually.
        if (wasCreatedByAutomatedSync(tenant, existingAttr.getAttributeId())) {
          toDeleteIds.add(existingAttr.getAttributeId());
          log.info(
              "Scheduling deletion of Contentful attribute {} (name='{}') because it's not in commercetools",
              existingAttr.getAttributeId(),
              attrName);
        } else {
          updatedAttributeLinks.add(createLink(existingAttr.getAttributeId()));
          log.info(
              "Preserving manually-created Contentful attribute {} (name='{}') not in commercetools",
              existingAttr.getAttributeId(),
              attrName);
        }
      }
    }

    // 2) Perform deletions after iteration
    for (String deleteId : toDeleteIds) {
      deleteEntry(tenant, deleteId);
    }

    // 3) Append new incoming attributes (in commercetools order) at the end
    for (CommercetoolsProductAttribute incomingAttr : normalAttrs) {
      String name = incomingAttr.getLabel().get("en");
      if (!processedIncomingNames.contains(name)) {
        // new attribute -> create and append
        CMAEntry newAttrEntry = createNewAttribute(tenant, incomingAttr);
        updatedAttributeLinks.add(createLink(newAttrEntry.getId()));
      }
    }

    //  Handle PPAG attributes (grouped logic)
    if (!ppagAttrs.isEmpty()) {
      handlePPAGAttributes(ppagAttrs, tenant, existing, updatedAttributeLinks);
    }

    // Update product with new attribute links
    // Patch product fields
    CMAEntry productEntry = contentfulEntryService.fetchOne(tenant, entryId);
    populateProductFields(
        productEntry, productKey, productName, productVersion, variant, updatedAttributeLinks);
    saveAndPublish(tenant, productEntry);
  }

  private void handlePPAGAttributes(
      List<CommercetoolsProductAttribute> ppagAttrs,
      String tenant,
      ContentfulProduct existing,
      List<CMAResource> updatedAttributeLinks) {

    // Group incoming PPAG attrs by audience
    Map<String, List<CommercetoolsProductAttribute>> groupedByAudience =
        ppagAttrs.stream().collect(Collectors.groupingBy(attr -> getAudienceType(attr.getName())));

    // Check if PPAG entry exists already in Contentful
    Optional<ContentfulProduct.ProductAttribute> existingPPAGOpt =
        existing.getAttributes().stream()
            .filter(
                attr ->
                    attr.getAttributeName() != null
                        && attr.getAttributeName().startsWith(PPAG_ATTRIBUTE_NAME))
            .findFirst();

    if (existingPPAGOpt.isEmpty()) {
      // no PPAG entry yet -> create everything from scratch
      CMAEntry ppagEntry = createGroupedPPAGAttribute(tenant, ppagAttrs);
      updatedAttributeLinks.add(createLink(ppagEntry.getId()));
      return;
    }

    // Otherwise, update existing
    ContentfulProduct.ProductAttribute ppagEntry = existingPPAGOpt.get();
    List<ContentfulProduct.AttributeGroup> existingGroups = ppagEntry.getAttributeGroups();
    Map<String, ContentfulProduct.AttributeGroup> existingGroupsByAudience =
        existingGroups.stream()
            .collect(Collectors.toMap(ContentfulProduct.AttributeGroup::getAudienceName, g -> g));

    List<CMAResource> updatedGroupsLinks = new ArrayList<>();

    // Update or create audiences
    for (Map.Entry<String, List<CommercetoolsProductAttribute>> entry :
        groupedByAudience.entrySet()) {
      String audience = entry.getKey();
      List<CommercetoolsProductAttribute> incomingAttrs = entry.getValue();

      if (existingGroupsByAudience.containsKey(audience)) {
        // Audience already exists → sync attributes
        ContentfulProduct.AttributeGroup existingGroup = existingGroupsByAudience.get(audience);
        syncAudienceAttributes(tenant, existingGroup, incomingAttrs);
        updatedGroupsLinks.add(createLink(existingGroup.getAttributeAudienceId()));
      } else {
        // New audience → create it
        CMAEntry newGroup = createGroupedAudience(tenant, audience, incomingAttrs);
        updatedGroupsLinks.add(createLink(newGroup.getId()));
      }
    }

    // Delete audiences removed from Commercetools
    for (ContentfulProduct.AttributeGroup oldGroup : existingGroups) {
      if (!groupedByAudience.containsKey(oldGroup.getAudienceName())) {
        deleteEntry(tenant, oldGroup.getAttributeAudienceId());
        log.info(
            "Deleted audience '{}' from PPAG since it's no longer in commercetools",
            oldGroup.getAudienceName());
      }
    }

    // Update the PPAG Size entry with new audience links
    CMAEntry ppagCmaEntry = contentfulEntryService.fetchOne(tenant, ppagEntry.getAttributeId());
    ppagCmaEntry.setField("attributeGroups", LOCALE_EN_GB, updatedGroupsLinks);
    saveAndPublish(tenant, ppagCmaEntry);

    updatedAttributeLinks.add(createLink(ppagCmaEntry.getId()));
  }

  private CMAEntry createGroupedAudience(
      String tenant, String audience, List<CommercetoolsProductAttribute> attrs) {

    List<CMAResource> attributeRefs = new ArrayList<>();
    for (CommercetoolsProductAttribute attr : attrs) {
      CMAEntry newAttr = createNewAttribute(tenant, attr);
      attributeRefs.add(createLink(newAttr.getId()));
    }

    CMAEntry groupEntry = new CMAEntry();
    groupEntry.setField(PPAG_AUDIENCE_NAME_FIELD, LOCALE_EN_GB, audience);
    groupEntry.setField(PPAG_AUDIENCE_ALIAS_FIELD, LOCALE_EN_GB, audience);
    groupEntry.setField(PPAG_AUDIENCE_ATTRIBUTES_FIELD, LOCALE_EN_GB, attributeRefs);

    return saveAndPublishNew(tenant, groupEntry, PPAG_GROUPED_ATTRIBUTE_CONTENT_TYPE);
  }

  private void syncAudienceAttributes(
      String tenant,
      ContentfulProduct.AttributeGroup existingGroup,
      List<CommercetoolsProductAttribute> incomingAttrs) {

    CMAEntry groupEntry =
        contentfulEntryService.fetchOne(tenant, existingGroup.getAttributeAudienceId());

    // Extract current attribute links (preserve this order)
    List<LinkedTreeMap<String, Object>> attrLinks =
        (List<LinkedTreeMap<String, Object>>)
            groupEntry.getField(PPAG_AUDIENCE_ATTRIBUTES_FIELD, LOCALE_EN_GB);

    Map<String, String> existingAttrIdsByName = new LinkedHashMap<>();

    if (attrLinks != null) {
      for (LinkedTreeMap<String, Object> link : attrLinks) {
        Map<String, Object> sys = (Map<String, Object>) link.get("sys");
        if (sys != null && "Entry".equals(sys.get("linkType"))) {
          String attrId = (String) sys.get("id");

          CMAEntry attrEntry = contentfulEntryService.fetchOne(tenant, attrId);
          String attrName = (String) attrEntry.getField("attributeName", LOCALE_EN_GB);

          if (attrName != null) {
            existingAttrIdsByName.put(attrName, attrId);
          }
        }
      }
    }

    // Step 2: Determine which attributes to keep (same order as Contentful)
    List<CMAResource> updatedAttributeLinks = new ArrayList<>();

    for (Map.Entry<String, String> existing : existingAttrIdsByName.entrySet()) {
      String existingName = existing.getKey();
      boolean stillExists =
          incomingAttrs.stream().anyMatch(a -> a.getLabel().get("en").equals(existingName));

      if (stillExists) {
        updatedAttributeLinks.add(createLink(existing.getValue()));
      } else {
        deleteEntry(tenant, existing.getValue());
        log.info(
            "Deleted attribute '{}' (id={}) from audience '{}'",
            existingName,
            existing.getValue(),
            existingGroup.getAudienceName());
      }
    }

    // Step 3: Add new attributes at the end (only ones not already present)
    Set<String> existingNames = existingAttrIdsByName.keySet();
    for (CommercetoolsProductAttribute attr : incomingAttrs) {
      String name = attr.getLabel().get("en");

      if (!existingNames.contains(name)) {
        CMAEntry newAttr = createNewAttribute(tenant, attr);
        updatedAttributeLinks.add(createLink(newAttr.getId()));
        log.info(
            "Added new attribute '{}' at the end of audience '{}'",
            name,
            existingGroup.getAudienceName());
      }
    }

    // Step 4: Update the groupedAudience entry in Contentful
    groupEntry.setField(PPAG_AUDIENCE_ATTRIBUTES_FIELD, LOCALE_EN_GB, updatedAttributeLinks);
    saveAndPublish(tenant, groupEntry);
  }

  public void deleteProduct(String productId, String tenant) {
    log.info("Unpublishing and deleting product {}", productId);

    ContentfulProduct contentfulProduct = queryProduct(productId, tenant);
    if (contentfulProduct == null) {
      log.warn("Product {} not found, nothing to delete", productId);
      return;
    }

    // Delete all attributes and their values
    if (contentfulProduct.getAttributes() != null) {
      for (ContentfulProduct.ProductAttribute attribute : contentfulProduct.getAttributes()) {
        deleteAttributeAndValues(tenant, attribute);
      }
    }

    // Finally delete the product and remove its reference from ProductPage
    deleteEntry(tenant, productId);
    removeProductPagesThatReferenceProduct(tenant, productId);

    log.info("Successfully deleted product {} ", productId);
  }

  private void populateProductFields(
      CMAEntry entry,
      String productKey,
      String productName,
      String productVersion,
      CommercetoolsProductVariant variant,
      List<CMAResource> attributes) {

    entry.setField("productKey", LOCALE_EN_GB, productKey);
    entry.setField("productName", LOCALE_EN_GB, productName);
    entry.setField("productVersion", LOCALE_EN_GB, productVersion);
    entry.setField("variantKey", LOCALE_EN_GB, variant.getSku());
    entry.setField("variantId", LOCALE_EN_GB, variant.getId().toString());

    if (attributes != null && !attributes.isEmpty()) {
      entry.setField("attributes", LOCALE_EN_GB, attributes);
    }
  }

  private List<CMAResource> createAttributeValues(
      String tenant, List<CommercetoolsProductAttributeValue> values) {
    List<CMAResource> valueLinks = new ArrayList<>();

    for (CommercetoolsProductAttributeValue value : values) {
      String valueName = getValueName(value);
      if (valueName == null) continue;

      CMAEntry valueEntry = new CMAEntry();
      valueEntry.setField("attributeValueName", LOCALE_EN_GB, valueName);
      CMAEntry created = saveAndPublishNew(tenant, valueEntry, ATTRIBUTE_VALUE_CONTENT_TYPE);
      valueLinks.add(createLink(created.getId()));
    }

    return valueLinks;
  }

  private CMAEntry createNewAttribute(String tenant, CommercetoolsProductAttribute attribute) {
    CMAEntry attrEntry = new CMAEntry();
    attrEntry.setField("attributeName", LOCALE_EN_GB, attribute.getLabel().get("en"));
    attrEntry.setField("attributeCategory", LOCALE_EN_GB, getAttributeType(attribute.getName()));
    if (isPPAGAttribute(attribute)) {
      attrEntry.setField("attributeType", LOCALE_EN_GB, "Input Box");
      attrEntry.setField("defaultSelection", LOCALE_EN_GB, 0);
    }
    List<CMAResource> valueLinks = createAttributeValues(tenant, attribute.getValue());
    if (!valueLinks.isEmpty()) {
      attrEntry.setField("attributeValues", LOCALE_EN_GB, valueLinks);
    }

    return saveAndPublishNew(tenant, attrEntry, ATTRIBUTE_CONTENT_TYPE);
  }

  private CMAEntry createGroupedPPAGAttribute(
      String tenant, List<CommercetoolsProductAttribute> ppagAttributes) {

    Map<String, List<CommercetoolsProductAttribute>> groupedByAudience =
        ppagAttributes.stream()
            .collect(Collectors.groupingBy(attr -> getAudienceType(attr.getName())));

    List<CMAResource> attributeGroupRefs = new ArrayList<>();

    for (Map.Entry<String, List<CommercetoolsProductAttribute>> entry :
        groupedByAudience.entrySet()) {
      String audience = entry.getKey();
      List<CommercetoolsProductAttribute> audienceAttrs = entry.getValue();

      CMAEntry groupedAttrEntry = createGroupedAudience(tenant, audience, audienceAttrs);

      attributeGroupRefs.add(new CMALink(groupedAttrEntry));
    }

    CMAEntry ppagAttrEntry = new CMAEntry();
    ppagAttrEntry.setField("attributeName", LOCALE_EN_GB, PPAG_ATTRIBUTE_NAME);
    ppagAttrEntry.setField("attributeCategory", LOCALE_EN_GB, PPAG_ATTRIBUTE_CATEGORY);
    ppagAttrEntry.setField("attributeType", LOCALE_EN_GB, PPAG_ATTRIBUTE_TYPE);
    ppagAttrEntry.setField("shouldTreatAsGroupedQuantity", LOCALE_EN_GB, true);
    ppagAttrEntry.setField("attributeGroups", LOCALE_EN_GB, attributeGroupRefs);

    return saveAndPublishNew(tenant, ppagAttrEntry, ATTRIBUTE_CONTENT_TYPE);
  }

  private void updateAttributeValues(
      String tenant,
      String attributeId,
      List<CommercetoolsProductAttributeValue> incomingValues,
      List<ContentfulProduct.ProductAttributeValue> existingValues) {

    // defensive null -> empty lists
    List<CommercetoolsProductAttributeValue> incoming =
        incomingValues == null ? Collections.emptyList() : incomingValues;
    List<ContentfulProduct.ProductAttributeValue> existing =
        existingValues == null ? Collections.emptyList() : existingValues;

    // Build incoming map in commercetools order. Keep first occurrence if duplicates.
    Map<String, CommercetoolsProductAttributeValue> incomingByName = new LinkedHashMap<>();
    for (CommercetoolsProductAttributeValue v : incoming) {
      String name = getValueName(v);
      if (name == null) {
        log.warn(
            "Skipping incoming attribute value with no name (tenant={}, attributeId={})",
            tenant,
            attributeId);
        continue;
      }
      if (incomingByName.putIfAbsent(name, v) != null) {
        log.warn(
            "Duplicate incoming value name '{}' - ignoring later occurrence (tenant={}, attributeId={})",
            name,
            tenant,
            attributeId);
      }
    }

    List<CMAResource> updatedValueLinks = new ArrayList<>();
    Set<String> processedIncomingNames = new HashSet<>();
    List<String> toDeleteIds = new ArrayList<>();

    // 1) Iterate existing Contentful values in their stored order to preserve it
    for (ContentfulProduct.ProductAttributeValue existingVal : existing) {
      String existingName = existingVal.getAttributeValueName();
      if (existingName == null) {
        log.warn(
            "Existing Contentful attribute value has null name (id={}) - skipping (tenant={})",
            existingVal.getAttributeValueId(),
            tenant);
        continue;
      }

      if (incomingByName.containsKey(existingName)) {
        // still present in incoming -> reuse and preserve order
        updatedValueLinks.add(createLink(existingVal.getAttributeValueId()));
        processedIncomingNames.add(existingName);
      } else {
        // no longer present -> schedule delete
        toDeleteIds.add(existingVal.getAttributeValueId());
      }
    }

    // 2) Delete removed values AFTER iteration (avoid mutating the list while iterating)
    for (String deleteId : toDeleteIds) {
      deleteEntry(tenant, deleteId);
    }

    // 3) Append new incoming values (in commercetools order) at the end
    for (CommercetoolsProductAttributeValue incomingVal : incoming) {
      String name = getValueName(incomingVal);
      if (name == null) continue;
      if (!processedIncomingNames.contains(name)) {
        // create new Contentful value entry and append
        CMAEntry newValueEntry = new CMAEntry();
        newValueEntry.setField("attributeValueName", LOCALE_EN_GB, name);
        CMAEntry created = null;
        created = saveAndPublishNew(tenant, newValueEntry, ATTRIBUTE_VALUE_CONTENT_TYPE);
        if (created != null && created.getId() != null) {
          updatedValueLinks.add(createLink(created.getId()));
          processedIncomingNames.add(name);
          log.info(
              "Created new attribute value '{}' -> id={} (tenant={})",
              name,
              created.getId(),
              tenant);
        } else {
          log.error(
              "Create returned null or missing id for '{}' (tenant={}, attributeId={})",
              name,
              tenant,
              attributeId);
        }
      }
    }

    // 4) Update the attribute entry with the final ordered list of value links
    CMAEntry attrEntry = contentfulEntryService.fetchOne(tenant, attributeId);
    attrEntry.setField("attributeValues", LOCALE_EN_GB, updatedValueLinks);
    saveAndPublish(tenant, attrEntry);
  }

  private void deleteAttributeAndValues(
      String tenant, ContentfulProduct.ProductAttribute attribute) {
    try {
      log.info("Deleting attribute {} and its values", attribute.getAttributeName());

      // Delete all attribute values first
      if (attribute.getAttributeValues() != null) {
        for (ContentfulProduct.ProductAttributeValue value : attribute.getAttributeValues()) {
          deleteEntry(tenant, value.getAttributeValueId());
        }
      }
      // Then delete the attribute itself
      deleteEntry(tenant, attribute.getAttributeId());

    } catch (Exception e) {
      log.error("Error deleting attribute {}: {}", attribute.getAttributeName(), e.getMessage(), e);
      // Continue with other attributes even if one fails
    }
  }

  private boolean hasValuesChanged(
      List<CommercetoolsProductAttributeValue> incomingValues,
      List<ContentfulProduct.ProductAttributeValue> existingValues) {

    Set<String> incomingNames =
        incomingValues.stream()
            .map(this::getValueName)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());

    Set<String> existingNames =
        existingValues.stream()
            .map(ContentfulProduct.ProductAttributeValue::getAttributeValueName)
            .collect(Collectors.toSet());

    return !incomingNames.equals(existingNames);
  }

  private String getAttributeType(String attributeName) {
    if (attributeName == null || attributeName.length() < 3) {
      return null;
    }
    String suffix = attributeName.substring(attributeName.length() - 3).toUpperCase();
    return ("LOV".equals(suffix) || "LOR".equals(suffix)) ? suffix : null;
  }

  private String getValueName(CommercetoolsProductAttributeValue value) {
    return Optional.ofNullable(value.getLabel()).map(labels -> labels.get("en")).orElse(null);
  }

  private CMAResource createLink(String id) {
    return new CMALink(new CMAEntry().setId(id));
  }

  /**
   * Determines whether a Contentful entry was created by the automated sync process rather than
   * authored manually by a user in Contentful.
   *
   * <p>We distinguish the two by comparing the entry's {@code createdBy} user against the tenant's
   * configured sync service-account user: entries created by that account originated from the sync,
   * while anything else was created manually and must be preserved.
   *
   * <p>The method fails safe by returning {@code true} (treat as sync-created) whenever the origin
   * cannot be determined — no sync user configured, missing entry/metadata, or a lookup error — so
   * that the sync's normal clean-up behaviour is preserved when in doubt.
   *
   * @param tenant the tenant whose sync user configuration should be used
   * @param entryId the Contentful entry id to inspect
   * @return {@code true} if the entry was (or is assumed to have been) created by the automated
   *     sync; {@code false} only when it can be confirmed as manually authored
   */
  private boolean wasCreatedByAutomatedSync(String tenant, String entryId) {
    String syncUserId =
        tenantConfigurationService.getTenantConfiguration(tenant).getContentfulSyncUserId();
    // No sync user configured: we can't tell origins apart, so preserve current behaviour and treat
    // everything as
    // sync-created.
    if (syncUserId == null || syncUserId.isBlank()) {
      return true;
    }
    try {
      CMAEntry entry = contentfulEntryService.fetchOne(tenant, entryId);
      // Missing entry or metadata: can't read the creator, so fail safe to sync-created.
      if (entry == null || entry.getSystem() == null) {
        return true;
      }
      CMALink createdBy = entry.getSystem().getCreatedBy();
      if (createdBy == null) {
        return true;
      }
      // Created by the configured sync user => automated; any other user => manually authored.
      return syncUserId.equals(createdBy.getId());
    } catch (Exception e) {
      log.warn(
          "Could not resolve createdBy for entry {} on tenant {} — treating as sync-created",
          entryId,
          tenant,
          e);
      return true;
    }
  }

  private boolean isValidForSync(CommercetoolsProductAttribute attribute, boolean isRuleBased) {
    String name = attribute.getName();
    //        if ("Prepress_Parameters_URL___LOV".equals(name)) {
    //          return false;
    //        }

    if (isRuleBased) {
      return attribute.isSelectable();
    }

    List<CommercetoolsProductAttributeValue> values = attribute.getValue();
    if (values.size() > 1) {
      return true;
    }
    return name != null && name.endsWith("___LOR");
  }

  /**
   * Determines if the given attribute qualifies as a PPAG attribute. PPAG attributes: - Start with
   * "Quantity_" - End with "___LOR" - Contain one of: "age", "size", "male", "female"
   */
  private boolean isPPAGAttribute(CommercetoolsProductAttribute attribute) {
    if (attribute == null || attribute.getName() == null) {
      return false;
    }

    String nameLower = attribute.getName().toLowerCase();
    boolean hasRequiredPattern =
        nameLower.startsWith(PPAG_PREFIX) && nameLower.endsWith(PPAG_SUFFIX);
    boolean hasPPAGKeyword = PPAG_KEYWORDS.stream().anyMatch(nameLower::contains);

    return hasRequiredPattern && hasPPAGKeyword;
  }

  /**
   * Determines the audience type for a PPAG attribute. - "Kids" if the attribute name includes
   * "age" or "kids" - "Male" if it includes "male" (and not "female") - "Female" if it includes
   * "female" - "Unisex" if it includes "size" or does not match any of the above
   */
  private String getAudienceType(String attributeName) {
    if (attributeName == null || attributeName.isBlank()) {
      return AUDIENCE_UNISEX;
    }

    String nameLower = attributeName.toLowerCase();

    if (nameLower.contains("age") || nameLower.contains("kids")) {
      return AUDIENCE_KIDS;
    }
    if (nameLower.contains("female")) {
      return AUDIENCE_FEMALE;
    }
    if (nameLower.contains("male")) {
      return AUDIENCE_MALE;
    }
    if (nameLower.contains("size")) {
      return AUDIENCE_UNISEX;
    }

    return AUDIENCE_UNISEX;
  }

  private CMAEntry saveAndPublishNew(String tenant, CMAEntry entry, String contentType) {
    CMAEntry created = contentfulEntryService.create(tenant, entry, contentType);
    contentfulEntryService.publish(tenant, created);
    return created;
  }

  private void saveAndPublish(String tenant, CMAEntry entry) {
    CMAEntry updated = contentfulEntryService.update(tenant, entry);
    contentfulEntryService.publish(tenant, updated);
  }

  private void deleteEntry(String tenant, String id) {
    CMAEntry entry = new CMAEntry().setId(id);
    contentfulEntryService.unpublish(tenant, entry);
    contentfulEntryService.delete(tenant, entry);
  }

  public List<CDAEntry> fetchAllMatchingProducts(
      String tenant, String productKey, String variantKey) {
    CDAArray result =
        contentfulEntryService.fetchAll(PRODUCT_CONTENT_TYPE, "productKey", productKey, tenant);

    return result.items().stream()
        .map(CDAEntry.class::cast)
        .filter(entry -> productKey.equals(entry.getField("productKey")))
        .filter(entry -> variantKey == null || variantKey.equals(entry.getField("variantKey")))
        .toList();
  }

  public void removeProductPagesThatReferenceProduct(String tenant, String productId) {
    CDAArray result =
        contentfulEntryService.fetchAll(
            PRODUCT_PAGE_CONTENT_TYPE, "product.sys.id", productId, tenant);

    List<CDAEntry> productPages = result.items().stream().map(CDAEntry.class::cast).toList();

    if (productPages.isEmpty()) {
      log.info("No productPage entries found linking to product {}", productId);
      return;
    }

    for (CDAEntry page : productPages) {
      CMAEntry draftPage = contentfulEntryService.fetchOne(tenant, page.id());
      draftPage.setField("product", LOCALE_EN_GB, null);
      contentfulEntryService.update(tenant, draftPage);
      log.info("Removed reference to product {} from productPage {}", productId, page.id());
    }
  }

  public String getProductPageIdFromSeo(String seoId, String tenant) {
    log.debug("Finding productPage that references SEO: {}", seoId);

    CDAArray productPages =
        contentfulEntryService.fetchAll("productPage", "seo.sys.id", seoId, tenant);

    if (productPages.items().isEmpty()) {
      log.warn("No productPage found for SEO: {}", seoId);
      return null;
    }

    String productPageId = productPages.items().get(0).id();
    log.debug("Found productPage {} for SEO {}", productPageId, seoId);
    return productPageId;
  }

  public String getProductPageIdFromSearchableContent(String searchableContentId, String tenant) {

    log.debug("Finding productPage that references searchableContent: {}", searchableContentId);

    CDAArray productPages =
        contentfulEntryService.fetchAll(
            "productPage", "searchableContent.sys.id", searchableContentId, tenant);

    if (productPages.items().isEmpty()) {
      log.warn("No productPage found for searchableContent: {}", searchableContentId);
      return null;
    }

    String productPageId = productPages.items().get(0).id();
    log.debug("Found productPage {} for searchableContent {}", productPageId, searchableContentId);
    return productPageId;
  }

  public String getProductPageIdFromProduct(String productId, String tenant) {

    log.debug("Finding productPage that references product: {}", productId);

    CDAArray productPages =
        contentfulEntryService.fetchAll("productPage", "product.sys.id", productId, tenant);

    if (productPages.items().isEmpty()) {
      log.warn("No productPage found for product: {}", productId);
      return null;
    }

    String productPageId = productPages.items().get(0).id();
    log.debug("Found productPage {} for product {}", productPageId, productId);
    return productPageId;
  }

  public String getProductPageIdFromAttribute(String attributeId, String tenant) {

    log.debug("Finding product that contains attribute: {}", attributeId);

    // Step 1: Find product containing this attribute
    CDAArray products =
        contentfulEntryService.fetchAll("product", "attributes.sys.id", attributeId, tenant);

    if (products.items().isEmpty()) {
      log.warn("No product found containing attribute: {}", attributeId);
      return null;
    }

    String productId = products.items().get(0).id();
    log.debug("Found product {} containing attribute {}", productId, attributeId);

    // Step 2: Find productPage containing this product
    return getProductPageIdFromProduct(productId, tenant);
  }

  public String getProductPageIdFromAttributeValue(String attributeValueId, String tenant) {

    log.debug("Finding parent attribute for attributeValue: {}", attributeValueId);

    // search for attribute that contains this attributeValue
    CDAArray attributes =
        contentfulEntryService.fetchAll(
            "attribute", "attributeValues.sys.id", attributeValueId, tenant);

    if (attributes.items().isEmpty()) {
      log.error("No attribute found containing attributeValue: {}", attributeValueId);
      return null;
    }

    String attributeId = attributes.items().get(0).id();
    log.debug("Found parent attribute {} for attributeValue {}", attributeId, attributeValueId);

    // Step 2: Find product → productPage
    return getProductPageIdFromAttribute(attributeId, tenant);
  }
}
