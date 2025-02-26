package com.tradeprint.product.service.clients.retrofit;

import java.util.Map;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;
import retrofit2.http.Url;

public interface SlackApiClient {

  @POST
  Call<Void> postMessage(@Url String url, @Body Map<String, Object> payload);
}
