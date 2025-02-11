package com.tradeprint.product.service.clients.retrofit;

import com.tradeprint.product.service.models.auth.CommercetoolsAuthToken;
import retrofit2.Call;
import retrofit2.http.Header;
import retrofit2.http.Headers;
import retrofit2.http.POST;
import retrofit2.http.Query;

/** Retrofit client interface to generate Commercetools Auth. */
public interface CommercetoolsOauthClient {

  @POST("oauth/token")
  @Headers("Content-Type: application/json")
  Call<CommercetoolsAuthToken> getCtoolsAuthToken(
      @Query("grant_type") String grantType, @Header("Authorization") String authorizationHeader);
}
