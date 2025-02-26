package com.tradeprint.product.service.services.website;

import static com.tradeprint.product.service.constant.CommonConstant.APPLICATION_NAME;
import static com.tradeprint.product.service.enums.ServiceNames.WEBSITE_PRICING_SERVICE;

import com.tradeprint.product.service.clients.retrofit.WebsitePricingServiceClient;
import com.tradeprint.product.service.exceptions.BusinessException;
import com.tradeprint.product.service.exceptions.RetrofitResponseCodeHandler;
import com.tradeprint.product.service.models.pricing.website.WebsitePricingRequest;
import com.tradeprint.product.service.models.pricing.website.WebsitePricingResponse;
import java.io.IOException;
import lombok.AllArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import retrofit2.Response;

/** Contains implementation for website pricing service. */
@Service
@AllArgsConstructor
@Slf4j
public class WebsitePricingService {
  private final WebsitePricingServiceClient websitePricingServiceClient;
  private final RetrofitResponseCodeHandler retrofitErrorHandler;

  @SneakyThrows
  public WebsitePricingResponse fetchPricingQuotes(WebsitePricingRequest request) {
    try {
      Response<WebsitePricingResponse> response =
          websitePricingServiceClient.calculateCartPriceQuote(APPLICATION_NAME, request).execute();
      retrofitErrorHandler.throwErrorIfResponseNotOk(
          response, WEBSITE_PRICING_SERVICE.getServiceName(), null);
      return response.body();
    } catch (IOException e) {
      throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR.value(), e.getMessage());
    }
  }
}
