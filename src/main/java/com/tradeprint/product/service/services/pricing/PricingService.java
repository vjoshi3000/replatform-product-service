package com.tradeprint.product.service.services.pricing;

import com.tradeprint.product.service.models.pricegrid.PriceGridRequest;
import com.tradeprint.product.service.models.pricegrid.PriceGridResponse;

public interface PricingService {
  PriceGridResponse getPriceGrid(PriceGridRequest request);
}
