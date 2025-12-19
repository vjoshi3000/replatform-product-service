package com.tradeprint.product.service.clients.retrofit;

import com.tradeprint.product.service.models.ContentfulSitemapResponse;
import com.tradeprint.product.service.models.contentful.ContentfulProduct;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Query;

public interface ContentfulGraphqlClient {

  @GET("content/v1/spaces/{spaceId}/environments/{environmentId}")
  Call<ResponseBody> fetchEntry(@Header("X-Tenant") String tenant, @Query("query") String query);

  @GET("content/v1/spaces/{spaceId}/environments/{environmentId}")
  Call<ContentfulProduct> queryProduct(
      @Header("X-Tenant") String tenant, @Query("query") String query);

  @GET("content/v1/spaces/{spaceId}/environments/{environmentId}")
  Call<ContentfulSitemapResponse> fetchSitemapData(
      @Header("X-Tenant") String tenant, @Query("query") String query);
}
