package com.tradeprint.product.service.clients.retrofit;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface ContentfulGraphqlClient {

  @GET("content/v1/spaces/{spaceId}/environments/{environment}")
  Call<ResponseBody> fetchEntry(
      @Path("spaceId") String spaceId,
      @Path("environment") String environment,
      @Header("Authorization") String authorization,
      @Query("query") String query);
}
