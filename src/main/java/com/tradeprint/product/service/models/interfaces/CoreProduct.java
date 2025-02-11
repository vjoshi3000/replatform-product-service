package com.tradeprint.product.service.models.interfaces;

import com.tradeprint.product.service.models.common.ProductSelection;

public interface CoreProduct {
  String getId();

  java.util.List<ProductSelection> getSelections();

  java.util.List<ProductSelection> getVariableAttributes();

  String getProductConfigUrl();

  String getMcpSku();

  Integer getMcpVersion();

  Integer getVersion();

  String getName();
}
