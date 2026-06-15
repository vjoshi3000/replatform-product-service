package com.tradeprint.product.service.utils.logger;

import java.util.List;
import java.util.Set;

public class LoggerConfig {
  public static final List<String> ignoreRoutes =
      List.of("/health", "/favicon.ico", "api-docs", "swagger");

  /**
   * HTTP methods whose request/response bodies should be logged. GET/HEAD are excluded because
   * their response bodies can be large and are not useful to log in full.
   */
  private static final Set<String> BODY_LOGGABLE_METHODS = Set.of("POST", "PUT", "PATCH", "DELETE");

  /** Maximum number of characters of a body that will be logged before it is truncated. */
  public static final int MAX_BODY_LOG_LENGTH = 10_000;

  /**
   * Upper bound on the body size we are willing to fully parse into a JSON tree for sanitization.
   * Bodies larger than this are masked with a cheap linear pass and truncated instead of being
   * parsed and re-serialized in full, so a single oversized payload cannot dominate CPU/memory.
   */
  public static final int MAX_BODY_PARSE_LENGTH = 50_000;

  /**
   * URI markers for "low priority" (non-vital) areas - category, indexing, product sync,
   * recommender and sitemap. For these, successful response bodies are not logged to keep
   * log/Sentry volume down; request payloads and error responses are still logged.
   */
  private static final List<String> LOW_PRIORITY_ROUTE_MARKERS =
      List.of("/categories", "/index", "/reindex-all", "/sync", "/recommender", "/sitemap");

  public static boolean isRouteIgnored(String route) {
    for (String ignoreRoute : ignoreRoutes) {
      if (route.contains(ignoreRoute)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Returns whether request/response bodies should be logged for the given HTTP method.
   *
   * @param method the HTTP method (case-insensitive).
   * @return {@code true} for POST/PUT/PATCH/DELETE, {@code false} otherwise.
   */
  public static boolean isBodyLoggableMethod(String method) {
    return method != null && BODY_LOGGABLE_METHODS.contains(method.toUpperCase());
  }

  /**
   * Returns whether the given route belongs to a low-priority (non-vital) area whose successful
   * response bodies should not be logged.
   *
   * @param route the request URI.
   * @return {@code true} for category/indexing/sync/recommender/sitemap routes.
   */
  public static boolean isLowPriorityRoute(String route) {
    if (route == null) {
      return false;
    }
    for (String marker : LOW_PRIORITY_ROUTE_MARKERS) {
      if (route.contains(marker)) {
        return true;
      }
    }
    return false;
  }
}
