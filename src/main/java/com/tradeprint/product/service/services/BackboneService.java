package com.tradeprint.product.service.services;

import static com.tradeprint.product.service.constant.ServiceNames.BACKBONE_SERVICE;

import com.fasterxml.jackson.databind.JsonNode;
import com.tradeprint.product.service.clients.retrofit.BackboneClient;
import com.tradeprint.product.service.exceptions.RetrofitResponseCodeHandler;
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
import lombok.AllArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import retrofit2.Call;
import retrofit2.Response;

@Slf4j
@Service
@AllArgsConstructor
public class BackboneService {
  private final BackboneClient backboneClient;
  private final RetrofitResponseCodeHandler retrofitResponseCodeHandler;

  @SneakyThrows
  public CommercetoolsProduct getProductByKey(String productKey, String tenant) {
    Response<CommercetoolsProduct> response =
        backboneClient.getExpandedProduct(productKey, tenant).execute();
    retrofitResponseCodeHandler.throwErrorIfResponseNotOk(
        response, BACKBONE_SERVICE, "Failed to fetch product from backbone by key " + productKey);
    return response.body();
  }

  @SneakyThrows
  public CommercetoolsSyncAvailability getProductVersion(String productKey, String tenant) {
    Response<CommercetoolsSyncAvailability> response =
        backboneClient.getProductSyncAvailability(productKey, tenant).execute();
    retrofitResponseCodeHandler.throwErrorIfResponseNotOk(
        response,
        BACKBONE_SERVICE,
        "Failed to fetch product version from backbone by key " + productKey);

    return response.body();
  }

  @SneakyThrows
  public JsonNode getProductConfigUrl(String productIdOrKey, JsonNode selection, String tenant) {
    Response<JsonNode> response =
        backboneClient.getProductConfigUrl(productIdOrKey, selection, tenant).execute();
    retrofitResponseCodeHandler.throwErrorIfResponseNotOk(
        response,
        BACKBONE_SERVICE,
        "Failed to fetch config url from backbone for product " + productIdOrKey);
    return response.body();
  }

  @SneakyThrows
  public JsonNode getExpandedProductSelection(
      String productKey, String variantId, Boolean cached, Boolean staged, String tenant) {
    Call<JsonNode> call =
        backboneClient.getExpandedProduct(productKey, variantId, cached, staged, tenant);
    Response<JsonNode> response = call.execute();
    retrofitResponseCodeHandler.throwErrorIfResponseNotOk(
        response,
        BACKBONE_SERVICE,
        "Failed to fetch expanded product from backbone by key " + productKey);
    return response.body();
  }

  @SneakyThrows
  public BackbonePriceQuantityListResponse getPriceQuantityList(
      PriceQuantityListRequest request, String tenant) {
    Call<BackbonePriceQuantityListResponse> call =
        backboneClient.getPriceQuantityList(request, tenant);
    Response<BackbonePriceQuantityListResponse> response = call.execute();
    retrofitResponseCodeHandler.throwErrorIfResponseNotOk(
        response,
        BACKBONE_SERVICE,
        "Failed to fetch product pricing from backbone by key " + request.getProductKey());
    return response.body();
  }

  @SneakyThrows
  public PriceQuantityListResponse getShippingMethodPricing(
      BackboneShippingMethodPricingRequest request, String tenant) {
    Call<PriceQuantityListResponse> call = backboneClient.getShippingMethodPricing(request, tenant);
    Response<PriceQuantityListResponse> response = call.execute();
    retrofitResponseCodeHandler.throwErrorIfResponseNotOk(
        response,
        BACKBONE_SERVICE,
        "Failed to fetch shipping method pricing from backbone for product type "
            + request.getProductTypeId());
    return response.body();
  }

  @SneakyThrows
  public JsonNode getPricingVerbose(
      String lineItemId, CostVerboseRequest costVerboseRequest, String tenant) {
    Call<JsonNode> call = backboneClient.getPricingVerbose(costVerboseRequest, tenant);
    Response<JsonNode> response = call.execute();
    retrofitResponseCodeHandler.throwErrorIfResponseNotOk(
        response,
        BACKBONE_SERVICE,
        "Failed to fetch pricing verbose from backbone for lineItemId " + lineItemId);
    return response.body();
  }

  @SneakyThrows
  public PostCodeZoneResponse getZoneByPONumber(
      String lineItemId, String postalCode, String tenant) {
    Call<PostCodeZoneResponse> call = backboneClient.getZoneByPONumber(postalCode, tenant);
    Response<PostCodeZoneResponse> response = call.execute();
    retrofitResponseCodeHandler.throwErrorIfResponseNotOk(
        response,
        BACKBONE_SERVICE,
        "Failed to fetch zone from backbone for lineItemId "
            + lineItemId
            + ", postalCode "
            + postalCode);
    return response.body();
  }

  @SneakyThrows
  public ShippingOptionsResponse getShippingPriceWithEligibility(
      ShippingOptionsResponse scoreRequestPayload, String tenant) {
    Call<ShippingOptionsResponse> call =
        backboneClient.getShippingPriceWithEligibility(scoreRequestPayload, tenant);
    Response<ShippingOptionsResponse> response = call.execute();
    retrofitResponseCodeHandler.throwErrorIfResponseNotOk(
        response,
        BACKBONE_SERVICE,
        "Failed to fetch shipping price with eligibility from backbone for cartId "
            + scoreRequestPayload.getCartId());
    return response.body();
  }

  @SneakyThrows
  public RecalculateArrivalDateResponse recalculateArrivalDate(
      String lineItemId, String shippingMethod, ShipDateRequest shipDateRequest, String tenant) {
    Call<RecalculateArrivalDateResponse> call =
        backboneClient.recalculateArrivalDate(shipDateRequest, tenant);
    Response<RecalculateArrivalDateResponse> response = call.execute();
    retrofitResponseCodeHandler.throwErrorIfResponseNotOk(
        response,
        BACKBONE_SERVICE,
        "Failed to recalculate arrival date from backbone for lineItemId "
            + lineItemId
            + ", shippingMethod "
            + shippingMethod);
    return response.body();
  }

  @SneakyThrows
  public JsonNode getShippingTaxDraft(
      String lineItemId, ShippingTaxDraftRequest shippingTaxDraftRequest, String tenant) {
    Call<JsonNode> call = backboneClient.getShippingTaxDraft(shippingTaxDraftRequest, tenant);
    Response<JsonNode> response = call.execute();
    retrofitResponseCodeHandler.throwErrorIfResponseNotOk(
        response,
        BACKBONE_SERVICE,
        "Failed to fetch shipping tax draft from backbone for lineItemId " + lineItemId);
    return response.body();
  }
}
