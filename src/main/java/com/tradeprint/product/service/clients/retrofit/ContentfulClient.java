package com.tradeprint.product.service.clients.retrofit;

import com.tradeprint.product.service.models.contentful.*;
import com.tradeprint.product.service.utils.contentful.ContentfulQueryBuilder;
import java.util.Map;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Headers;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.QueryMap;

/**
 * Retrofit client interface for Contentful Management API operations.
 *
 * <p>Handles direct communication with Contentful's API for entry management including: - Entry
 * creation and updates - JSON Patch operations - Entry publishing lifecycle - Entry querying and
 * retrieval
 *
 * <p>Uses tenant-specific headers for space/environment configuration management.
 */
public interface ContentfulClient {

  /**
   * Creates a new Contentful entry from a draft
   *
   * @param tenant Tenant identifier for space/environment configuration
   * @param contentfulContentType Content type ID (e.g., "product", "attribute")
   * @param entry Draft entry data to create
   * @return Call wrapper with the created ContentfulEntry
   */
  @Headers("Content-Type: application/vnd.contentful.management.v1+json")
  @POST("spaces/{spaceId}/environments/{environmentId}/entries")
  Call<ContentfulEntry> createEntry(
      @Header("X-Tenant") String tenant,
      @Header("X-Contentful-Content-Type") String contentfulContentType,
      @Body ContentfulEntryDraft entry);

  /**
   * Creates a new Contentful entry from a draft using custom entryId
   *
   * @param tenant Tenant identifier for space/environment configuration
   * @param contentfulContentType Content type ID (e.g., "product", "attribute")
   * @param entry Draft entry data to create
   * @return Call wrapper with the created ContentfulEntry
   */
  @Headers("Content-Type: application/vnd.contentful.management.v1+json")
  @PUT("spaces/{spaceId}/environments/{environmentId}/entries/{entryId}")
  Call<ContentfulEntry> createEntryWithCustomEntryId(
      @Path("entryId") String entryId,
      @Header("X-Tenant") String tenant,
      @Header("X-Contentful-Content-Type") String contentfulContentType,
      @Body ContentfulEntryDraft entry);

  /**
   * Applies JSON Patch operations to an existing entry
   *
   * @param entryId Target entry ID to modify
   * @param tenant Tenant space/environment configuration
   * @param contentfulContentType Content type ID for validation
   * @param contentfulVersion Current entry version for optimistic locking
   * @param requestBody JSON Patch operations array
   * @return Call wrapper with operation response
   */
  @Headers("Content-Type: application/json-patch+json")
  @PATCH("spaces/{spaceId}/environments/{environmentId}/entries/{entryId}")
  Call<ResponseBody> patchEntry(
      @Path("entryId") String entryId,
      @Header("X-Tenant") String tenant,
      @Header("X-Contentful-Content-Type") String contentfulContentType,
      @Header("X-Contentful-Version") Integer contentfulVersion,
      @Body RequestBody requestBody);

  /**
   * Publishes an entry to make it publicly available
   *
   * @param entryId ID of the entry to publish
   * @param tenant Tenant configuration identifier
   * @param contentfulVersion Entry version to publish
   * @return Call wrapper with publish operation result
   */
  @Headers("Content-Type: application/vnd.contentful.management.v1+json")
  @PUT("spaces/{spaceId}/environments/{environmentId}/entries/{entryId}/published")
  Call<ResponseBody> publishEntry(
      @Path("entryId") String entryId,
      @Header("X-Tenant") String tenant,
      @Header("X-Contentful-Version") Integer contentfulVersion);

  @POST("spaces/{spaceId}/environments/{environmentId}/bulk_actions/publish")
  Call<ResponseBody> bulkPublish(
      @Header("X-Tenant") String tenant, @Body BulkPublishRequest request);

  @POST("spaces/{spaceId}/environments/{environmentId}/bulk_actions/unpublish")
  Call<ResponseBody> bulkUnpublish(
      @Header("X-Tenant") String tenant, @Body BulkUnpublishRequest request);

  /**
   * Retrieves a specific Contentful entry by ID
   *
   * @param entryId Contentful's system ID of the entry
   * @param tenant Tenant space/environment configuration
   * @return Call wrapper with the fetched ContentfulEntry
   */
  @GET("spaces/{spaceId}/environments/{environmentId}/entries/{entryId}")
  Call<ContentfulEntry> fetchEntry(
      @Path("entryId") String entryId, @Header("X-Tenant") String tenant);

  /**
   * Executes a parameterized query against Contentful entries
   *
   * @param tenant Tenant configuration identifier
   * @param queryParams Query parameters built using {@link ContentfulQueryBuilder}
   * @return Call wrapper with query results in ContentfulProductQuery format
   */
  @GET("spaces/{spaceId}/environments/{environmentId}/entries")
  Call<ContentfulProductQuery> queryContentful(
      @Header("X-Tenant") String tenant, @QueryMap Map<String, Object> queryParams);

  /**
   * Unpublishes an entry to remove it from public availability
   *
   * @param entryId ID of the entry to unpublish
   * @param tenant Tenant configuration identifier
   * @param contentfulVersion Entry version to unpublish
   * @return Call wrapper with unpublish operation result
   */
  @Headers("Content-Type: application/vnd.contentful.management.v1+json")
  @DELETE("spaces/{spaceId}/environments/{environmentId}/entries/{entryId}/published")
  Call<ContentfulEntry> unpublishEntry(
      @Path("entryId") String entryId,
      @Header("X-Tenant") String tenant,
      @Header("X-Contentful-Version") Integer contentfulVersion);

  /**
   * Deletes a Contentful entry
   *
   * @param entryId ID of the entry to delete
   * @param tenant Tenant configuration identifier
   * @return Call wrapper with delete operation result
   */
  @Headers("Content-Type: application/vnd.contentful.management.v1+json")
  @DELETE("spaces/{spaceId}/environments/{environmentId}/entries/{entryId}")
  Call<ContentfulEntry> deleteEntry(
      @Path("entryId") String entryId, @Header("X-Tenant") String tenant);

  /**
   * Executes a parameterized query against Contentful entries to fetch Contentful Product Page
   *
   * @param tenant Tenant configuration identifier
   * @param queryParams Query parameters built using {@link ContentfulQueryBuilder}
   * @return Call wrapper with query results in ContentfulProductPageQuery format
   */
  @GET("spaces/{spaceId}/environments/{environmentId}/entries")
  Call<ContentfulProductPageQuery> queryContentfulProductPage(
      @Header("X-Tenant") String tenant, @QueryMap Map<String, Object> queryParams);
}
