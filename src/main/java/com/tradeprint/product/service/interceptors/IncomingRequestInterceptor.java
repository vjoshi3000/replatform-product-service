package com.tradeprint.product.service.interceptors;

import static com.tradeprint.product.service.constant.CommonConstant.START_TIME;

import com.tradeprint.product.service.utils.logger.LoggerConfig;
import com.tradeprint.product.service.utils.logger.LoggingService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;
import org.springframework.web.util.WebUtils;

/**
 * Interceptor to log incoming requests and responses.
 *
 * <p>For GET/HEAD the request line and response status are logged, but the response body is not (it
 * can be large; inbound errors are logged separately by the exception handler).
 *
 * <p>For POST/PUT/PATCH/DELETE the request payload is always logged. The response body is logged
 * for vital routes, and for any error response (status >= 400) regardless of route; successful
 * responses on low-priority routes (category/indexing/sync/recommender/sitemap) are logged without
 * a body to reduce log volume.
 */
@Component
public class IncomingRequestInterceptor implements HandlerInterceptor {

  private final LoggingService loggingService;

  public IncomingRequestInterceptor(LoggingService loggingService) {
    this.loggingService = loggingService;
  }

  @Override
  public boolean preHandle(
      HttpServletRequest request, HttpServletResponse response, Object handler) {
    String uri = request.getRequestURI();
    // Low-priority routes (category/index/sync/recommender/sitemap) skip the request line entirely;
    // their successes are not logged, and any error is logged in afterCompletion + the exception
    // handler. We can't know the status yet here, so suppressing the request line is the only way
    // to keep successful low-priority calls fully silent.
    if (!LoggerConfig.isRouteIgnored(uri) && !LoggerConfig.isLowPriorityRoute(uri)) {
      loggingService.log(request);
    }
    request.setAttribute(START_TIME, System.currentTimeMillis());
    return true;
  }

  @Override
  public void afterCompletion(
      HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
    String uri = request.getRequestURI();
    if (LoggerConfig.isRouteIgnored(uri)) {
      return;
    }

    boolean isError = response.getStatus() >= 400;
    // Low-priority success: log nothing (errors fall through and are still logged below).
    if (LoggerConfig.isLowPriorityRoute(uri) && !isError) {
      return;
    }

    if (LoggerConfig.isBodyLoggableMethod(request.getMethod())) {
      boolean logResponseBody = isError || !LoggerConfig.isLowPriorityRoute(uri);
      // Request payload is always logged; response body only for vital routes or error responses.
      loggingService.logResponse(
          request.getMethod(),
          request.getRequestURI(),
          response.getStatus(),
          elapsedMillis(request),
          extractRequestBytes(request),
          logResponseBody ? extractResponseBytes(response) : null,
          logResponseBody);
    } else {
      // GET/HEAD: log status/duration only, never the (potentially large) response body.
      loggingService.log(request, response);
    }
  }

  private long elapsedMillis(HttpServletRequest request) {
    Object start = request.getAttribute(START_TIME);
    if (start instanceof Long startTime) {
      return System.currentTimeMillis() - startTime;
    }
    return 0L;
  }

  private byte[] extractRequestBytes(HttpServletRequest request) {
    ContentCachingRequestWrapper wrapper =
        WebUtils.getNativeRequest(request, ContentCachingRequestWrapper.class);
    return wrapper == null ? null : wrapper.getContentAsByteArray();
  }

  private byte[] extractResponseBytes(HttpServletResponse response) {
    ContentCachingResponseWrapper wrapper =
        WebUtils.getNativeResponse(response, ContentCachingResponseWrapper.class);
    return wrapper == null ? null : wrapper.getContentAsByteArray();
  }
}
