package com.tradeprint.product.service.utils;

import com.tradeprint.product.service.exceptions.BusinessException;
import com.tradeprint.product.service.exceptions.ErrorCode;

public class ContentfulTenantResolver {

  public static String resolveTenant(String environment) {
    if (environment == null) {
      return "tradeprint-prod";
    }

    switch (environment.toLowerCase()) {
      case "dev" -> {
        return "tradeprint-dev";
      }
      case "stage" -> {
        return "tradeprint-stage";
      }
      case "master" -> {
        return "tradeprint-prod";
      }
      default -> throw new BusinessException(ErrorCode.BAD_REQUEST, "Unknown Environment");
    }
  }
}
