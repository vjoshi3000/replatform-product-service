package com.tradeprint.product.service.services;

import com.tradeprint.product.service.clients.retrofit.BackboneClient;
import com.tradeprint.product.service.models.commercetools.CommercetoolsProduct;
import com.tradeprint.product.service.models.commercetools.CommercetoolsSyncAvailability;
import lombok.AllArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import retrofit2.Response;

@Slf4j
@Service
@AllArgsConstructor
public class BackboneService {
  private final BackboneClient backboneClient;

  @SneakyThrows
  public CommercetoolsProduct getProductByKey(String key, String tenant) {
    Response<CommercetoolsProduct> response =
        backboneClient.getProductByProductKey(key, tenant).execute();
    return response.body();
  }

  @SneakyThrows
  public String getProductVersion(String productKey, String tenant) {
    Response<CommercetoolsSyncAvailability> response =
        backboneClient.getProductSyncAvailability(productKey, tenant).execute();
    if (response != null && response.body() != null) {
      return response.body().getAvailableCurrentVersion();
    }
    return null;
  }
}
