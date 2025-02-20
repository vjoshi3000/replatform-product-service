package com.tradeprint.product.service.clients.retrofit;

import com.tradeprint.product.service.models.PimProduct;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;

public interface ProductOrchestrationClient {
  @GET("v3/products/{productId}/versions/{version}")
  Call<PimProduct> getProductDetails(
      @Path("productId") String productId, @Path("version") int version);
}
