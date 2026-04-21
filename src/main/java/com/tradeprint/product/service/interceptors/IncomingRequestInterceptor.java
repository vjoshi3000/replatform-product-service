package com.tradeprint.product.service.interceptors;

import static com.tradeprint.product.service.constant.CommonConstant.START_TIME;

import com.tradeprint.product.service.utils.logger.LoggerConfig;
import com.tradeprint.product.service.utils.logger.LoggingService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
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
    if (!LoggerConfig.isRouteIgnored(request.getRequestURI())) {
      loggingService.log(request);
    }
    request.setAttribute(START_TIME, System.currentTimeMillis());
    return true;
  }

  @Override
  public void afterCompletion(
      HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex)
      throws Exception {
    if (!LoggerConfig.isRouteIgnored(request.getRequestURI())) {
      loggingService.log(request, response);
    }
  }
}
