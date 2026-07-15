package com.tradeprint.product.service.services.shipping;

import com.tradeprint.product.service.models.shipping.ShippingOptionsPayload;
import com.tradeprint.product.service.models.shipping.ShippingOptionsRequest;

public interface ShippingService {

  ShippingOptionsPayload getShippingOptions(ShippingOptionsRequest request, String tenant);
}
