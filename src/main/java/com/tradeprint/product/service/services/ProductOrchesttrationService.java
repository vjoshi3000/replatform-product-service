package com.tradeprint.product.service.services;

import com.tradeprint.product.service.clients.retrofit.ProductOrchestartionClient;
import com.tradeprint.product.service.exceptions.RetrofitResponseCodeHandler;
import com.tradeprint.product.service.models.Product;
import lombok.AllArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import retrofit2.Call;
import retrofit2.Response;

@Service
@AllArgsConstructor
@Slf4j
public class ProductOrchesttrationService {

  private final ProductOrchestartionClient productOrchestartionClient;
  private final RetrofitResponseCodeHandler responseCodeHandler;

  @SneakyThrows
  public Product getProduct(String productId, Integer version) {
    Call<Product> call = productOrchestartionClient.getProductDetails(productId, version);
    Response<Product> response = call.execute();
    responseCodeHandler.throwErrorIfRespnseNotOk(response, "PRODUCT_ORCHESTRATION_SERVICE", null);
    return response.body();
  }
}
