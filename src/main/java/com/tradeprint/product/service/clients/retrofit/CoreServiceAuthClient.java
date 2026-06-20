package com.tradeprint.product.service.clients.retrofit;

import com.fasterxml.jackson.databind.JsonNode;
import com.tradeprint.product.service.models.auth.CoreServiceLoginResponse;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Headers;
import retrofit2.http.POST;

/** Retrofit client interface to authenticate against the core-service {@code /login} endpoint. */
public interface CoreServiceAuthClient {

  @POST("login")
  @Headers("Content-Type: application/json")
  Call<CoreServiceLoginResponse> login(@Body JsonNode loginRequest);
}
