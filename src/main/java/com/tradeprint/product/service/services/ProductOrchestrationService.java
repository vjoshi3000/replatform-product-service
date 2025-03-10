package com.tradeprint.product.service.services;

import static com.tradeprint.product.service.constant.ServiceNames.PRODUCT_ORCHESTRATION_SERVICE;

import com.tradeprint.product.service.clients.retrofit.ProductOrchestrationClient;
import com.tradeprint.product.service.exceptions.BusinessException;
import com.tradeprint.product.service.exceptions.RetrofitResponseCodeHandler;
import com.tradeprint.product.service.models.PimProduct;
import lombok.AllArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import retrofit2.Call;
import retrofit2.Response;

/**
 * Service handling communication with the Product Orchestration Service for product data retrieval.
 */
@Service
@AllArgsConstructor
@Slf4j
public class ProductOrchestrationService {

  private final ProductOrchestrationClient productOrchestrationClient;
  private final RetrofitResponseCodeHandler responseCodeHandler;

  /**
   * Retrieves product details from the orchestration service.
   *
   * @param productId Unique identifier of the product to retrieve
   * @param version Specific version of the product to fetch
   * @return Complete product data from the PIM system
   * @throws BusinessException If the request fails or returns non-OK status
   */
  @SneakyThrows
  public PimProduct getProduct(String productId, Integer version) {
    Call<PimProduct> call = productOrchestrationClient.getProductDetails(productId, version);
    Response<PimProduct> response = call.execute();
    responseCodeHandler.throwErrorIfResponseNotOk(
        response,
        PRODUCT_ORCHESTRATION_SERVICE,
        "Product with ID: " + productId + "version " + version + " not found in PIM");
    return response.body();
  }
}
