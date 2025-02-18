package com.tradeprint.product.service.clients.retrofit;

import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;

public interface ContentfulClient {

  // Create a new entry
  @POST("spaces/{spaceId}/environments/{environmentId}/entries")
  Call<ResponseBody> createEntry(
      @Path("spaceId") String spaceId,
      @Path("environmentId") String environmentId,
      @Path("entryId") String entryId,
      @Header("Authorization") String authorization,
      @Header("Content-Type") String contentType,
      @Header("X-Contentful-Content-Type") String contentfulContentType,
      @Body RequestBody requestBody);

  // Update an existing entry
  @PUT("spaces/{spaceId}/environments/{environmentId}/entries/{entryId}")
  Call<ResponseBody> updateEntry(
      @Path("spaceId") String spaceId,
      @Path("environmentId") String environmentId,
      @Path("entryId") String entryId,
      @Header("Authorization") String authorization,
      @Header("Content-Type") String contentType,
      @Header("X-Contentful-Content-Type") String contentfulContentType,
      @Body RequestBody requestBody);

  // Delete an entry
  @DELETE("spaces/{spaceId}/environments/{environmentId}/entries/{entryId}")
  Call<ResponseBody> deleteEntry(
      @Path("spaceId") String spaceId,
      @Path("environmentId") String environmentId,
      @Path("entryId") String entryId,
      @Header("Authorization") String authorization);

  // Publish an entry
  @PUT("spaces/{spaceId}/environments/{environmentId}/entries/{entryId}/published")
  Call<ResponseBody> publishEntry(
      @Path("spaceId") String spaceId,
      @Path("environmentId") String environmentId,
      @Path("entryId") String entryId,
      @Header("Authorization") String authorization);

  // Publish entries in batch
  @POST("spaces/{spaceId}/environments/{environmentId}/bulk_actions/publish")
  Call<ResponseBody> publishBulkAction(
      @Path("spaceId") String spaceId,
      @Path("environmentId") String environmentId,
      @Header("Authorization") String authorization,
      @Body RequestBody requestBody);

  // Fetch an entry
  @GET("spaces/{spaceId}/environments/{environmentId}/entries/{entryId}")
  Call<ResponseBody> fetchEntry(
      @Path("spaceId") String spaceId,
      @Path("environmentId") String environmentId,
      @Path("entryId") String entryId,
      @Header("Authorization") String authorization);
}
