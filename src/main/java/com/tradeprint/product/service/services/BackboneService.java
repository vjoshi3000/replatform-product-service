package com.tradeprint.product.service.services;

import static com.tradeprint.product.service.constant.ServiceNames.BACKBONE_SERVICE;

import com.tradeprint.product.service.clients.retrofit.BackboneClient;
import com.tradeprint.product.service.exceptions.RetrofitResponseCodeHandler;
import com.tradeprint.product.service.models.commercetools.CommercetoolsProduct;
import com.tradeprint.product.service.models.commercetools.CommercetoolsSyncAvailability;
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
  public CommercetoolsProduct getExpandedProductSelection(
      String productKey, String variantId, String tenant) {
    Call<CommercetoolsProduct> call =
        (variantId == null || variantId.isBlank())
            ? backboneClient.getExpandedProduct(productKey, tenant)
            : backboneClient.getExpandedProduct(productKey, variantId, tenant);
    Response<CommercetoolsProduct> response = call.execute();
    retrofitResponseCodeHandler.throwErrorIfResponseNotOk(
        response,
        BACKBONE_SERVICE,
        "Failed to fetch expanded product from backbone by key " + productKey);
    return response.body();
  }
}
