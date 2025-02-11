package com.tradeprint.product.service.clients.retrofit;

import com.tradeprint.product.service.models.product.selection.ProductSelectorRequest;
import com.tradeprint.product.service.models.product.selection.ProductSelectorResponse;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;
import retrofit2.http.Path;

public interface ProductSelectorApiClient {
  // TODO: Please Ignore this file. This will soon be deprecated as FE will no longer use this
  // Endpoint.
  @POST("v1/products/{productKey}/versions/{productVersion}:validate")
  Call<ProductSelectorResponse> validateProductSelection(
      @Path("productKey") String productKey,
      @Path("productVersion") String productVersion,
      @Body ProductSelectorRequest request);
}
