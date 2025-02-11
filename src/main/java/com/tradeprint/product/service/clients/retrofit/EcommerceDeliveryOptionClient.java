package com.tradeprint.product.service.clients.retrofit;

import com.tradeprint.product.service.models.cartevaluation.CartEvaluation;
import com.tradeprint.product.service.models.cartevaluation.CartEvaluationDraft;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Headers;
import retrofit2.http.POST;
import retrofit2.http.Path;

public interface EcommerceDeliveryOptionClient {
  @Headers({"Accept: application/json"})
  @POST("/v1/ecommerceDeliveryGroups/{id}/cartEvaluations")
  Call<CartEvaluation> getCartEvaluation(
      @Path("id") String edoGroupId, @Body CartEvaluationDraft cartEvaluationDraft);
}
