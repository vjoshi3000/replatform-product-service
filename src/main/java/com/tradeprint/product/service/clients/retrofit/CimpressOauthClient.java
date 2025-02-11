package com.tradeprint.product.service.clients.retrofit;

import com.fasterxml.jackson.databind.JsonNode;
import com.tradeprint.product.service.models.auth.CimpressAuthToken;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Headers;
import retrofit2.http.POST;

/** Retrofit client interface to generate Cimpress Auth. */
public interface CimpressOauthClient {

  @POST("v2/token")
  @Headers("Content-Type: application/json")
  Call<CimpressAuthToken> getCimpressAuthToken(@Body JsonNode oAuthTokenRequest);
}
