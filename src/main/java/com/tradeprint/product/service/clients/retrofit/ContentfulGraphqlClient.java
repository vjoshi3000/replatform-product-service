package com.tradeprint.product.service.clients.retrofit;

import com.tradeprint.product.service.models.contentful.ContentfulProduct;
import com.tradeprint.product.service.models.contentful.ContentfulProductQueryResponse;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface ContentfulGraphqlClient {

  @GET("content/v1/spaces/{spaceId}/environments/{environmentId}")
  Call<ResponseBody> fetchEntry(
          @Header("X-Tenant") String tenant,
          @Query("query") String query);

  @GET("content/v1/spaces/{spaceId}/environments/{environmentId}")
  Call<ContentfulProduct> queryProduct(
          @Header("X-Tenant") String tenant,
          @Query("query") String query);
}
