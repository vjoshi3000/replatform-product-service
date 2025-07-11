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
 *
 * <p>This service provides methods for performing CRUD operations, patching, publishing, and
 * querying product entries in Contentful.
 *
 * <p><strong>Retry Behavior:</strong> Some methods that interact with Contentful APIs implement
 * retry logic for {@link RateLimitExceededException} with the following characteristics:
 *
 * <ul>
 *   <li>Maximum 3 retry attempts
 *   <li>Exponential backoff starting at 1 second
 *   <li>Backoff multiplier of 2 (doubles each retry)
 *   <li>Maximum backoff delay of 10 seconds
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
      maxAttempts = 3,
      backoff = @Backoff(delay = 1000, multiplier = 2, maxDelay = 10000))
  @SneakyThrows
  public JSONObject queryEntry(String entryId, String tenant) {

    String query = buildProductPageQuery(entryId);
    Response<ResponseBody> response = contentfulGraphqlClient.fetchEntry(tenant, query).execute();
    responseCodeHandler.throwErrorIfResponseNotOk(
        response, CONTENTFUL_SERVICE.serviceName, "Failed to query Entry from Contentful.");
    String jsonString = response.body().string();
    return new JSONObject(jsonString);
  }

  /**
   * Fallback method for {@link #queryEntry(String, String)} in case all retries fail.
   *
   * @param e the exception that caused the retry to fail
   * @param entryId the ID of the entry that was being queried
   * @param tenant the tenant for which the entry was being queried
   * @return never returns normally — always throws a {@link BusinessException}
   * @throws BusinessException indicating either too many requests or an internal server error
   */
  @Recover
  public ContentfulEntry recoverQueryEntry(Exception e, String entryId, String tenant) {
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

  /**
   * Queries a Contentful product by its entry ID for a given tenant.
   *
   * <p>If all retry attempts fail, the {@link #recoverQueryProduct(Exception, String, String)}
   * method is invoked.
   *
   * @param entryId the ID of the product entry to fetch
   * @param tenant the tenant context for the query
   * @return the {@link ContentfulProduct} object returned from the Contentful service
   * @throws RateLimitExceededException if rate limits are exceeded beyond retry attempts
   * @throws BusinessException for business rule violations or server errors
   */
  @Retryable(
      retryFor = {RateLimitExceededException.class},
      maxAttempts = 3,
      backoff = @Backoff(delay = 1000, multiplier = 2, maxDelay = 10000))
  @SneakyThrows
  public ContentfulProduct queryProduct(String entryId, String tenant) {

    String query = buildProductQuery(entryId);
    Response<ContentfulProduct> response =
        contentfulGraphqlClient.queryProduct(tenant, query).execute();
    responseCodeHandler.throwErrorIfResponseNotOk(
        response, CONTENTFUL_SERVICE.serviceName, "Failed to fetch Product from Contentful.");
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
  public ContentfulEntry recoverQueryProduct(Exception e, String entryId, String tenant) {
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
      maxAttempts = 3,
      backoff = @Backoff(delay = 1000, multiplier = 2, maxDelay = 10000))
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
  public ContentfulEntry recoverQueryProductPageWithProductId(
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
   * <p>If all retries fail, the {@link #recoverPatchAndPublishContentfulEntry(Exception,
   * ContentfulEntry, ArrayNode, String)} method is invoked.
   *
   * @param entry the Contentful entry to be patched and published
   * @param patchOps a {@link com.fasterxml.jackson.databind.node.ArrayNode} representing JSON Patch
   *     operations
   * @param tenant the tenant in which the entry resides
   * @throws RateLimitExceededException if rate limits are exceeded beyond retries
   * @throws BusinessException if any business or server error occurs during the operation
   */
  @Retryable(
      retryFor = {RateLimitExceededException.class},
      maxAttempts = 3,
      backoff = @Backoff(delay = 1000, multiplier = 2, maxDelay = 10000))
  @SneakyThrows
  public void patchAndPublishContentfulEntry(
      ContentfulEntry entry, ArrayNode patchOps, String tenant) {
    int currentVersion = entry.getVersion();
    patchContentfulEntry(entry.getId(), patchOps, entry.getContentTypeId(), currentVersion, tenant);
    publishEntry(entry.getId(), currentVersion + 1, tenant);
  }

  /**
   * Recovery method for {@link #patchAndPublishContentfulEntry(ContentfulEntry, ArrayNode, String)}
   * invoked when all retry attempts fail.
   *
   * <p>This method handles {@link RateLimitExceededException} by logging the error and throwing a
   * {@link BusinessException} with a "too many requests" error code. All other exceptions are also
   * wrapped and rethrown as {@link BusinessException}.
   *
   * @param e the exception that caused the retry to fail
   * @param entry the Contentful entry being patched and published
   * @param patchOps the JSON Patch operations that were applied
   * @param tenant the tenant context in which the operation occurred
   * @return never returns normally — always throws a {@link BusinessException}
   * @throws BusinessException indicating the root cause of failure
   */
  @Recover
  public ContentfulEntry recoverPatchAndPublishContentfulEntry(
      Exception e, ContentfulEntry entry, ArrayNode patchOps, String tenant) {
    if (e instanceof RateLimitExceededException) {
      log.error("Failed to patch and publish contentful entry");
      throw new BusinessException(
          ErrorCode.TOO_MANY_REQUESTS,
          "Failed to patch and publish contentful entry after retries: "
              + e.getMessage()
              + " ContentfulEntry: "
              + entry
              + " PatchOps: "
              + patchOps
              + ", Tenant: "
              + tenant);

    } else if (e instanceof BusinessException) {
      throw (BusinessException) e;
    } else {
      log.error(
          "Unexpected error while patching and publishing contentful entry - Tenant: {}, ContentfulEntry: {}, PatchOps: {}, Error: {}",
          tenant,
          entry,
          patchOps,
          e.getMessage(),
          e);
      throw new BusinessException(
          ErrorCode.SERVER_ERROR,
          "Unexpected error while patching and publishing contentful entry: "
              + e.getMessage()
              + " ContentfulEntry: "
              + entry
              + " PatchOps: "
              + patchOps
              + ", Tenant: "
              + tenant);
    }
  }

  /**
   * Creates a new Contentful entry based on the provided draft and tenant context.
   *
   * <p>This method sends a request to the Contentful API to create an entry of the specified type
   * using the values from {@link ContentfulEntryDraft}. If a {@link RateLimitExceededException} is
   * thrown during the request or the server responds with HTTP 429 (Too Many Requests), the method
   * is retried up to 3 times with exponential backoff (1s → 2s → 4s, max 10s).
   *
   * @param draft the {@link ContentfulEntryDraft} object containing entry type and fields
   * @param tenant the tenant under which the entry should be created
   * @return the {@link ContentfulEntry} object returned by the Contentful service
   * @throws RateLimitExceededException if rate limits are exceeded and retries fail
   * @throws BusinessException if other errors occur during entry creation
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
        response, ServiceNames.CONTENTFUL_SERVICE, "Failed to create Entry into contentful.");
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
      maxAttempts = 3,
      backoff = @Backoff(delay = 1000, multiplier = 2, maxDelay = 10000))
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
   * Publishes a Contentful entry by its ID and version for the specified tenant.
   *
   * <p>This method attempts to publish an entry to Contentful with up to 3 internal attempts in
   * case of version mismatch errors (HTTP 409). On each 409 conflict, the version is incremented,
   * assuming the conflict is due to an outdated version. If the request is successful, the method
   * returns.
   *
   * <p>Once retries are exhausted, {@link #recoverPublishEntry(Exception, String, Integer, String)}
   * is invoked.
   *
   * @param entryId the ID of the Contentful entry to publish
   * @param version the version of the entry to publish
   * @param tenant the tenant context for the Contentful space/environment
   * @throws RateLimitExceededException if rate limiting occurs
   * @throws BusinessException if publishing fails for non-retryable reasons
   */
  @Retryable(
      retryFor = {RateLimitExceededException.class},
      maxAttempts = 3,
      backoff = @Backoff(delay = 1000, multiplier = 2, maxDelay = 10000))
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
          response, ServiceNames.CONTENTFUL_SERVICE, "Failed to publish entry into Contentful.");
    }
  }

  /**
   * Recovery method for {@link #publishEntry(String, Integer, String)} triggered after retries
   * fail.
   *
   * <p>This method throws a {@link BusinessException} with the appropriate {@link ErrorCode}
   * depending on the root cause of the failure.
   *
   * @param e the exception that caused the retries to fail
   * @param entryId the ID of the Contentful entry being published
   * @param version the version of the Contentful entry being published
   * @param tenant the tenant associated with the Contentful environment
   * @return never returns normally — always throws a {@link BusinessException}
   * @throws BusinessException wrapping the original cause
   */
  @Recover
  public ContentfulEntry recoverPublishEntry(
      Exception e, String entryId, Integer version, String tenant) {
    if (e instanceof RateLimitExceededException) {
      log.error("Failed to publish entry after retries");
      throw new BusinessException(
          ErrorCode.TOO_MANY_REQUESTS,
          "Failed to publish entry after retries: "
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
          "Unexpected error while publishing entry - Tenant: {}, EntryId: {},Version: {}, Error: {}",
          tenant,
          entryId,
          version,
          e.getMessage(),
          e);
      throw new BusinessException(
          ErrorCode.SERVER_ERROR,
          "Unexpected error while publishing contentful entry: "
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
      maxAttempts = 3,
      backoff = @Backoff(delay = 1000, multiplier = 2, maxDelay = 10000))
  @SneakyThrows
  public void bulkPublishEntries(List<BulkPublishRequest.Item> items, String tenant) {
    if (items.isEmpty()) return;

    BulkPublishRequest request = new BulkPublishRequest();
    BulkPublishRequest.Entities entities = new BulkPublishRequest.Entities();
    entities.setItems(items);
    request.setEntities(entities);

    Response<ResponseBody> response = contentfulClient.bulkPublish(tenant, request).execute();
    responseCodeHandler.throwErrorIfResponseNotOk(
        response, ServiceNames.CONTENTFUL_SERVICE, "Failed To publish Bulk entry into contentful.");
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
   * @return never returns normally — always throws a {@link BusinessException}
   * @throws BusinessException indicating the root cause of the failure
   */
  @Recover
  public ContentfulEntry recoverBulkPublishEntries(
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
          response,
          ServiceNames.CONTENTFUL_SERVICE,
          "Failed To unpublish Bulk entry into contentful");
    }
  }

  /**
   * Patches an existing Contentful entry using JSON Patch operations.
   *
   * <p>This method applies a JSON Patch to a specific entry in Contentful for a given version and
   * tenant. If a version conflict (HTTP 409) is detected, the method increments the version and
   * retries up to 3 times to resolve the conflict.
   *
   * <p>If all retry attempts fail due to rate limiting, the associated {@code
   * recoverPatchContentfulEntry} method will be invoked.
   *
   * @param entryId the ID of the Contentful entry to be patched
   * @param patchOps the list of JSON Patch operations to apply
   * @param contentType the content type of the entry being patched
   * @param version the current version of the entry
   * @param tenant the tenant context for the operation
   * @throws BusinessException if the operation fails permanently due to an error
   */
  @Retryable(
      retryFor = {RateLimitExceededException.class},
      maxAttempts = 3,
      backoff = @Backoff(delay = 1000, multiplier = 2, maxDelay = 10000))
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
          response, ServiceNames.CONTENTFUL_SERVICE, "Failed to update Contentful Entry.");
    }
  }

  /**
   * Fallback method invoked when all retry attempts for {@code patchContentfulEntry} fail.
   *
   * @param e the exception that caused the retry mechanism to fail
   * @param entryId the ID of the Contentful entry
   * @param patchOps the patch operations that were attempted
   * @param contentType the content type of the entry
   * @param version the version used during patching
   * @param tenant the tenant under which the operation was executed
   * @return never returns normally; always throws a {@link BusinessException}
   * @throws BusinessException describing the root cause of failure
   */
  @Recover
  public ContentfulEntry recoverPatchContentfulEntry(
      Exception e,
      String entryId,
      ArrayNode patchOps,
      String contentType,
      int version,
      String tenant) {
    if (e instanceof RateLimitExceededException) {
      log.error("Failed to patch contentful entry after retries");
      throw new BusinessException(
          ErrorCode.TOO_MANY_REQUESTS,
          "Failed to patch contentful entry after retries: "
              + e.getMessage()
              + " EntryId: "
              + entryId
              + " PatchOps: "
              + patchOps
              + " ContentType: "
              + contentType
              + " Version: "
              + version
              + ", Tenant: "
              + tenant);

    } else if (e instanceof BusinessException) {
      throw (BusinessException) e;
    } else {
      log.error(
          "Unexpected error while patching contentful entry - Tenant: {}, EntryId: {}, PatchOps: {}, ContentType: {}, Version: {}, Error: {}",
          tenant,
          entryId,
          patchOps,
          contentType,
          version,
          e.getMessage(),
          e);
      throw new BusinessException(
          ErrorCode.SERVER_ERROR,
          "Unexpected error while patching contentful entries: "
              + e.getMessage()
              + " EntryId: "
              + entryId
              + " PatchOps: "
              + patchOps
              + " ContentType: "
              + contentType
              + " Version: "
              + version
              + ", Tenant: "
              + tenant);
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
      maxAttempts = 3,
      backoff = @Backoff(delay = 1000, multiplier = 2, maxDelay = 10000))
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
      maxAttempts = 3,
      backoff = @Backoff(delay = 1000, multiplier = 2, maxDelay = 10000))
  @SneakyThrows
  public List<ContentfulProductEntry> getAllProductsByProductKey(String productKey, String tenant) {
    Map<String, Object> queryParams =
        new ContentfulQueryBuilder()
            .contentType("product")
            .filterByField("productKey", productKey)
            .build();

    Response<ContentfulProductQuery> response =
        contentfulClient.queryContentful(tenant, queryParams).execute();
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
      maxAttempts = 3,
      backoff = @Backoff(delay = 1000, multiplier = 2, maxDelay = 10000))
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
      maxAttempts = 3,
      backoff = @Backoff(delay = 1000, multiplier = 2, maxDelay = 10000))
  @SneakyThrows
  public void unpublishAndDeleteEntryByEntryId(String entryId, Integer version, String tenant) {
    // Unpublish entry
    contentfulClient.unpublishEntry(entryId, tenant, version).execute();

    Response<ContentfulEntry> response = contentfulClient.deleteEntry(entryId, tenant).execute();
    responseCodeHandler.throwErrorIfResponseNotOk(response, "Contentful", null);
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
}
