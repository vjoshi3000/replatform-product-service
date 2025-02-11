package com.tradeprint.product.service.clients.retrofit;

import com.tradeprint.product.service.models.config.ProductConfiguration;
import java.util.Map;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;
import retrofit2.http.QueryMap;

public interface ProductConfigurationClient {
  @GET("/v1/products/{productKey}/versions/{version}:productconfiguration")
  Call<ProductConfiguration> getProductConfig(
      @Path("productKey") String productKey,
      @Path("version") int version,
      @QueryMap(encoded = true) Map<String, String> selections);
}
