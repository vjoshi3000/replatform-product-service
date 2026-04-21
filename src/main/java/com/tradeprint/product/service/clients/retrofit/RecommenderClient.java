package com.tradeprint.product.service.clients.retrofit;

import static com.tradeprint.product.service.constant.AuthConstant.X_TENANT;

import com.tradeprint.product.service.models.recommender.cimpress.BulkSyncCategoryRecommenderRequest;
import com.tradeprint.product.service.models.recommender.cimpress.BulkSyncProductRecommenderRequest;
import com.tradeprint.product.service.models.recommender.cimpress.RecommenderRequest;
import com.tradeprint.product.service.models.recommender.response.RecommenderServiceResponse;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.HTTP;
import retrofit2.http.Header;
import retrofit2.http.Headers;
import retrofit2.http.POST;
import retrofit2.http.PUT;

public interface RecommenderClient {

  @PUT("v2/items")
  @Headers("Content-Type: application/json")
  Call<RecommenderServiceResponse> putProductPageEntryToRecommender(
      @Body RecommenderRequest recommenderRequest, @Header(X_TENANT) String tenant);

  @HTTP(method = "DELETE", path = "v2/items", hasBody = true)
  @Headers("Content-Type: application/json")
  Call<RecommenderServiceResponse> deleteProductPageEntryFromRecommender(
      @Body RecommenderRequest recommenderRequest, @Header(X_TENANT) String tenant);

  @PUT("v2/categories")
  @Headers("Content-Type: application/json")
  Call<RecommenderServiceResponse> putCategoryPageEntryToRecommender(
      @Body RecommenderRequest recommenderRequest, @Header(X_TENANT) String tenant);

  @HTTP(method = "DELETE", path = "v2/categories", hasBody = true)
  @Headers("Content-Type: application/json")
  Call<RecommenderServiceResponse> deleteCategoryPageEntryFromRecommender(
      @Body RecommenderRequest recommenderRequest, @Header(X_TENANT) String tenant);

  @POST("v2/items")
  @Headers("Content-Type: application/json")
  Call<RecommenderServiceResponse> bulkSyncProductPagesToRecommender(
      @Body BulkSyncProductRecommenderRequest request, @Header(X_TENANT) String tenant);

  @POST("v2/categories")
  @Headers("Content-Type: application/json")
  Call<RecommenderServiceResponse> bulkSyncCategoryPagesToRecommender(
      @Body BulkSyncCategoryRecommenderRequest request, @Header(X_TENANT) String tenant);
}
