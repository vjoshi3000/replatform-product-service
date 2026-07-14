package com.tradeprint.product.service.clients.retrofit;

import com.fasterxml.jackson.databind.JsonNode;
import com.tradeprint.product.service.models.commercetools.CommercetoolsProduct;
import com.tradeprint.product.service.models.commercetools.CommercetoolsSyncAvailability;
import com.tradeprint.product.service.models.pricing.BackbonePriceQuantityListResponse;
import com.tradeprint.product.service.models.pricing.BackboneShippingMethodPricingRequest;
import com.tradeprint.product.service.models.pricing.PriceQuantityListRequest;
import com.tradeprint.product.service.models.pricing.PriceQuantityListResponse;
import com.tradeprint.product.service.models.shipping.CostVerboseRequest;
import com.tradeprint.product.service.models.shipping.PostCodeZoneResponse;
import com.tradeprint.product.service.models.shipping.RecalculateArrivalDateResponse;
import com.tradeprint.product.service.models.shipping.ShipDateRequest;
import com.tradeprint.product.service.models.shipping.ShippingOptionsResponse;
import com.tradeprint.product.service.models.shipping.ShippingTaxDraftRequest;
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

  @POST("pricing/v3/verbose")
  Call<JsonNode> getPricingVerbose(
      @Body CostVerboseRequest costVerboseRequest, @Header("x-tenant") String tenant);

  @GET("zone/v1/getzonebyponumber")
  Call<PostCodeZoneResponse> getZoneByPONumber(
      @Query("postalcode") String postalCode, @Header("x-tenant") String tenant);

  @POST("shipping/v1/shippingpricewithelgibility")
  Call<ShippingOptionsResponse> getShippingPriceWithEligibility(
      @Body ShippingOptionsResponse scoreRequestPayload, @Header("x-tenant") String tenant);

  @POST("shipping/v1/recalculatearrivaldate")
  Call<RecalculateArrivalDateResponse> recalculateArrivalDate(
      @Body ShipDateRequest shipDateRequest, @Header("x-tenant") String tenant);

  @POST("tax/v3/shipping/drafts")
  Call<JsonNode> getShippingTaxDraft(
      @Body ShippingTaxDraftRequest shippingTaxDraftRequest, @Header("x-tenant") String tenant);
}
