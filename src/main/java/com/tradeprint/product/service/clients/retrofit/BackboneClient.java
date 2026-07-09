package com.tradeprint.product.service.clients.retrofit;

import com.fasterxml.jackson.databind.JsonNode;
import com.tradeprint.product.service.models.commercetools.CommercetoolsProduct;
import com.tradeprint.product.service.models.commercetools.CommercetoolsSyncAvailability;
import com.tradeprint.product.service.models.pricing.BackbonePriceQuantityListResponse;
import com.tradeprint.product.service.models.pricing.BackboneShippingMethodPricingRequest;
import com.tradeprint.product.service.models.pricing.PriceQuantityListRequest;
import com.tradeprint.product.service.models.pricing.PriceQuantityListResponse;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface BackboneClient {
  @POST("products/v2/products/{productIdOrKey}/configUrl")
  Call<JsonNode> getProductConfigUrl(
      @Path("productIdOrKey") String productIdOrKey,
      @Body JsonNode selection,
      @Header("x-tenant") String tenant);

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

  @POST("pricing/v4/priceQuantityList")
  Call<BackbonePriceQuantityListResponse> getPriceQuantityList(
      @Body PriceQuantityListRequest request, @Header("x-tenant") String tenant);

  @POST("shipping/v1/shippingmethodpricing")
  Call<PriceQuantityListResponse> getShippingMethodPricing(
      @Body BackboneShippingMethodPricingRequest request, @Header("x-tenant") String tenant);
}
