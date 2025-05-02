package com.tradeprint.product.service.services;

import com.tradeprint.product.service.clients.retrofit.CommercetoolsClient;
import com.tradeprint.product.service.models.commercetools.CommercetoolsProduct;
import lombok.AllArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import retrofit2.Response;

@Slf4j
@Service
@AllArgsConstructor
public class CommercetoolsService {
  private final CommercetoolsClient commercetoolsClient;

  @SneakyThrows
  public CommercetoolsProduct getProductByKey(String tenant, String key) {
    Response<CommercetoolsProduct> response =
        commercetoolsClient.getProductByKey(tenant, key).execute();

    CommercetoolsProduct commercetoolsProduct = response.body();

    System.out.println(commercetoolsProduct);

    return commercetoolsProduct;
  }
}
