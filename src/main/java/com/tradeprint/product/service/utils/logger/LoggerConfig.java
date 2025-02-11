package com.tradeprint.product.service.utils.logger;

import java.util.List;

public class LoggerConfig {
  public static final List<String> ignoreRoutes =
      List.of("/health", "/favicon.ico", "api-docs", "swagger");

  public static boolean isRouteIgnored(String route) {
    for (String ignoreRoute : ignoreRoutes) {
      if (route.contains(ignoreRoute)) {
        return true;
      }
    }
    return false;
  }
}
