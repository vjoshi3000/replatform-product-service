package com.tradeprint.product.service.models.interfaces;

public interface CoreShippingDetails {
  CorePrice getPrice();

  CorePrice getListPrice();

  String getEcommerceDeliveryOptionLink();

  String getCartEvaluationLink();

  String getExpectedDeliveryDate();

  String getEcommerceDeliveryOptionId();
}
