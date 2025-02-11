package com.tradeprint.product.service.services.pricing;

import com.tradeprint.product.service.models.pricegrid.PriceGridRequest;
import com.tradeprint.product.service.models.pricegrid.PriceGridResponse;
import org.springframework.stereotype.Service;

@Service
public class V7PricingService implements PricingService {

  @Override
  public PriceGridResponse getPriceGrid(PriceGridRequest request) {
    return null;
  }
}
