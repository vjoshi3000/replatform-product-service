package com.tradeprint.product.service.interceptors;

import com.tradeprint.product.service.utils.logger.LoggerConfig;
import com.tradeprint.product.service.utils.logger.LoggingService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/** Interceptor to log request details for GET/DELETE/HEAD API. */
@Component
public class IncomingRequestInterceptor implements HandlerInterceptor {

  private final LoggingService loggingService;

  public IncomingRequestInterceptor(LoggingService loggingService) {
    this.loggingService = loggingService;
  }

  @Override
  public boolean preHandle(
      HttpServletRequest request, HttpServletResponse response, Object handler) {
    if (request.getMethod().equals(HttpMethod.GET.name())
        || request.getMethod().equals(HttpMethod.DELETE.name())
        || request.getMethod().equals(HttpMethod.HEAD.name())) {
      if (!LoggerConfig.isRouteIgnored(request.getRequestURI())) {
        loggingService.log(request);
      }
    }
    return true;
  }
}
