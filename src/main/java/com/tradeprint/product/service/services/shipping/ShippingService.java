package com.tradeprint.product.service.services.shipping;

import com.tradeprint.product.service.models.shipping.ShippingOptionsRequest;
import com.tradeprint.product.service.models.shipping.ShippingOptionsResponse;

public interface ShippingService {

  ShippingOptionsResponse getShippingOptions(ShippingOptionsRequest request, String tenant);
}
