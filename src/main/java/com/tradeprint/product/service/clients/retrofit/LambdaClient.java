package com.tradeprint.product.service.clients.retrofit;

import com.tradeprint.product.service.models.response.LambdaResponse;
import retrofit2.Call;
import retrofit2.http.POST;

public interface LambdaClient {
  @POST("/")
  Call<LambdaResponse> triggerGeneration();
}
