package com.tradeprint.product.service.clients.retrofit;

import com.tradeprint.product.service.ContentfulEntryDraft;
import com.tradeprint.product.service.models.AttributeEntry;
import com.tradeprint.product.service.models.AttributeValueEntry;
import com.tradeprint.product.service.models.ContentfulEntry;
import com.tradeprint.product.service.models.ContentfulQueryResponse;
import com.tradeprint.product.service.models.ProductEntry;

import java.util.Map;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Headers;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.QueryMap;

public interface ContentfulClient {

  // Create a new ProductEntry
  @Headers("Content-Type: application/vnd.contentful.management.v1+json")
  @POST("spaces/{spaceId}/environments/{environmentId}/entries")
  Call<ProductEntry> createProductEntry(
          @Header("X-Tenant") String tenant,
          @Header("X-Contentful-Content-Type") String contentfulContentType,
          @Body ContentfulEntryDraft entry);

  // Create a new AttributeEntry
  @Headers("Content-Type: application/vnd.contentful.management.v1+json")
  @POST("spaces/{spaceId}/environments/{environmentId}/entries")
  Call<AttributeEntry> createAttributeEntry(
          @Header("X-Tenant") String tenant,
          @Header("X-Contentful-Content-Type") String contentfulContentType,
          @Body ContentfulEntryDraft entry);

  // Create a new AttributeValueEntry
  @Headers("Content-Type: application/vnd.contentful.management.v1+json")
  @POST("spaces/{spaceId}/environments/{environmentId}/entries")
  Call<AttributeValueEntry> createAttributeValueEntry(
          @Header("X-Tenant") String tenant,
          @Header("X-Contentful-Content-Type") String contentfulContentType,
          @Body ContentfulEntryDraft entry);

  // Query Contentful entries based on dynamic query parameters
  @GET("spaces/{spaceId}/environments/{environmentId}/entries")
  Call<ContentfulQueryResponse> queryContentful(
          @Header("X-Tenant") String tenant,
          @QueryMap Map<String, Object> queryParams);

  // Create an entry with a custom ID
  @Headers("Content-Type: application/vnd.contentful.management.v1+json")
  @PUT("spaces/{spaceId}/environments/{environmentId}/entries/{entryId}")
  Call<ResponseBody> createEntryWithCustomId(
          @Path("entryId") String entryId,
          @Header("X-Tenant") String tenant,
          @Header("X-Contentful-Content-Type") String contentfulContentType,
          @Body RequestBody requestBody);

  // Update an existing entry
  @Headers("Content-Type: application/vnd.contentful.management.v1+json")
  @PUT("spaces/{spaceId}/environments/{environmentId}/entries/{entryId}")
  Call<ResponseBody> updateEntry(
          @Path("entryId") String entryId,
          @Header("X-Tenant") String tenant,
          @Header("X-Contentful-Content-Type") String contentfulContentType,
          @Body RequestBody requestBody);

  // Patch an existing entry using JSON Patch
  @Headers("Content-Type: application/json-patch+json")
  @PATCH("spaces/{spaceId}/environments/{environmentId}/entries/{entryId}")
  Call<ResponseBody> patchEntry(
          @Path("entryId") String entryId,
          @Header("X-Tenant") String tenant,
          @Header("X-Contentful-Content-Type") String contentfulContentType,
          @Header("X-Contentful-Version") Integer contentfulVersion,
          @Body RequestBody requestBody);

  // Publish an entry
  @Headers("Content-Type: application/vnd.contentful.management.v1+json")
  @PUT("spaces/{spaceId}/environments/{environmentId}/entries/{entryId}/published")
  Call<ResponseBody> publishEntry(
          @Path("entryId") String entryId,
          @Header("X-Tenant") String tenant,
          @Header("X-Contentful-Version") Integer contentfulVersion);

  // Fetch an entry (if needed, you can create separate methods for each type here as well)
  @GET("spaces/{spaceId}/environments/{environmentId}/entries/{entryId}")
  Call<ProductEntry> fetchProductEntry(
          @Path("entryId") String entryId,
          @Header("X-Tenant") String tenant);

  @GET("spaces/{spaceId}/environments/{environmentId}/entries/{entryId}")
  Call<AttributeEntry> fetchAttributeEntry(
          @Path("entryId") String entryId,
          @Header("X-Tenant") String tenant);

  @GET("spaces/{spaceId}/environments/{environmentId}/entries/{entryId}")
  Call<AttributeValueEntry> fetchAttributeValueEntry(
          @Path("entryId") String entryId,
          @Header("X-Tenant") String tenant);
}
