package com.tradeprint.product.service.clients.retrofit;

import com.fasterxml.jackson.databind.JsonNode;
import com.tradeprint.product.service.models.commercetools.CommercetoolsProduct;
import com.tradeprint.product.service.models.commercetools.CommercetoolsSyncAvailability;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface BackboneClient {
  @GET("products/v2/products/{productKey}/normalized/expanded")
  Call<CommercetoolsProduct> getExpandedProduct(
      @Path("productKey") String productKey, @Header("x-tenant") String tenant);

  @GET("products/v2/products/{productKey}/normalized/expanded")
  Call<JsonNode> getExpandedProduct(
      @Path("productKey") String productKey,
      @Query("variantId") String variantId,
      @Query("cached") Boolean cached,
      @Query("staged") Boolean staged,
      @Header("x-tenant") String tenant);

  @GET("product-management/sync/availability/{productKey}")
  Call<CommercetoolsSyncAvailability> getProductSyncAvailability(
      @Path("productKey") String productKey, @Header("x-tenant") String tenant);
}
