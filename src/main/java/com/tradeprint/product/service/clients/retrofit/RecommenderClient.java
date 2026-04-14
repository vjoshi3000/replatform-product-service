package com.tradeprint.product.service.clients.retrofit;

import com.tradeprint.product.service.models.recommender.cimpress.RecommenderRequest;
import com.tradeprint.product.service.models.recommender.response.RecommenderServiceResponse;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.HTTP;
import retrofit2.http.Header;
import retrofit2.http.Headers;
import retrofit2.http.PUT;

public interface RecommenderClient {

  @PUT("v2/items")
  @Headers("Content-Type: application/json")
  Call<RecommenderServiceResponse> putProductPageEntryToRecommender(
      @Body RecommenderRequest recommenderRequest, @Header("x-tenant") String tenant);

  @HTTP(method = "DELETE", path = "v2/items", hasBody = true)
  @Headers("Content-Type: application/json")
  Call<RecommenderServiceResponse> deleteProductPageEntryFromRecommender(
      @Body RecommenderRequest recommenderRequest, @Header("X-Tenant") String tenant);

  @PUT("v2/categories")
  @Headers("Content-Type: application/json")
  Call<RecommenderServiceResponse> putCategoryPageEntryToRecommender(
      @Body RecommenderRequest recommenderRequest, @Header("x-tenant") String tenant);

  @HTTP(method = "DELETE", path = "v2/categories", hasBody = true)
  @Headers("Content-Type: application/json")
  Call<RecommenderServiceResponse> deleteCategoryPageEntryFromRecommender(
      @Body RecommenderRequest recommenderRequest, @Header("X-Tenant") String tenant);
}
