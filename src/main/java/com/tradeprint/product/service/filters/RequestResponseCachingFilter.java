package com.tradeprint.product.service.filters;

import com.tradeprint.product.service.utils.logger.LoggerConfig;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.SneakyThrows;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

/**
 * Wraps incoming requests/responses in caching wrappers so their bodies can be logged after the
 * request has been handled.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class RequestResponseCachingFilter extends OncePerRequestFilter {

  @Override
  @SneakyThrows
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) {

    if (LoggerConfig.isRouteIgnored(request.getRequestURI())
        || !LoggerConfig.isBodyLoggableMethod(request.getMethod())) {
      filterChain.doFilter(request, response);
      return;
    }

    ContentCachingRequestWrapper requestWrapper = new ContentCachingRequestWrapper(request);

    if (LoggerConfig.isLowPriorityRoute(request.getRequestURI())) {
      filterChain.doFilter(requestWrapper, response);
      return;
    }

    ContentCachingResponseWrapper responseWrapper = new ContentCachingResponseWrapper(response);
    try {
      filterChain.doFilter(requestWrapper, responseWrapper);
    } finally {
      // Must copy the buffered body back to the real response, or the client receives an empty
      // body.
      responseWrapper.copyBodyToResponse();
    }
  }
}
