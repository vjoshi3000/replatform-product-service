package com.tradeprint.product.service.services.factory;

import com.tradeprint.product.service.exceptions.BusinessException;
import com.tradeprint.product.service.exceptions.ErrorCode;
import com.tradeprint.product.service.services.pricing.PricingService;
import com.tradeprint.product.service.services.pricing.V5PricingService;
import com.tradeprint.product.service.services.pricing.V7PricingService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@AllArgsConstructor
public class PricingServiceFactory {

  private final V5PricingService pricingServiceV5;
  private final V7PricingService pricingServiceV7;

  public PricingService getPricingService(String priceMode) {
    if ("v5".equalsIgnoreCase(priceMode)) {
      return pricingServiceV5;
    } else if ("v7".equalsIgnoreCase(priceMode)) {
      return pricingServiceV7;
    } else {
      throw new BusinessException(
          ErrorCode.BAD_REQUEST,
          "Invalid priceMode value: " + priceMode + ". Allowed values are 'v5' or 'v7'.");
    }
  }
}
