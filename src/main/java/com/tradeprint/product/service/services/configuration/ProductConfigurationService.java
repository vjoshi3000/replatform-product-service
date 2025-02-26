package com.tradeprint.product.service.services.configuration;

import com.tradeprint.product.service.clients.retrofit.ProductConfigurationClient;
import com.tradeprint.product.service.models.config.ProductConfiguration;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import retrofit2.Call;
import retrofit2.Response;

@Service
@AllArgsConstructor
@Slf4j
public class ProductConfigurationService {

  private final ProductConfigurationClient productConfigurationClient;

  public String getProductConfigurationUrl(
      Map<String, Object> selections, String productKey, int version, int quantity) {
    try {
      Map<String, String> queryMap = buildSelections(selections, quantity);
      Call<ProductConfiguration> call =
          productConfigurationClient.getProductConfig(productKey, version, queryMap);
      Response<ProductConfiguration> response = call.execute();
      if (response.isSuccessful() && response.body() != null) {
        return response.body().getEmbedded().getConfiguration().getUri();
      } else {
        String errorBody =
            response.errorBody() != null ? response.errorBody().string() : "Unknown error";
        log.error("Error fetching product configuration: {}", errorBody);
        return null;
      }
    } catch (IOException e) {
      log.error("Network error occurred: {}", e.getMessage(), e);
      return null;
    }
  }

  private Map<String, String> buildSelections(Map<String, Object> selections, int quantity) {
    Map<String, String> queryMap = new HashMap<>();
    selections.forEach(
        (key, value) -> queryMap.put(String.format("selections[%s]", key), String.valueOf(value)));
    queryMap.put("selections[Quantity]", String.valueOf(quantity));
    return queryMap;
  }
}
