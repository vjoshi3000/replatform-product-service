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
 *
 * <p>Only write methods (POST/PUT/PATCH/DELETE) are wrapped. GET/HEAD responses are intentionally
 * left unwrapped so that potentially large response bodies are never buffered in memory just to be
 * skipped during logging.
 *
 * <p>The request is always wrapped (its payload is always logged), but the response is only wrapped
 * for vital (non low-priority) routes. Low-priority routes (category/indexing/sync/recommender/
 * sitemap) never log successful response bodies, so buffering them just to discard them wastes
 * memory and a body copy; their error responses are still logged by the global exception handler.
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

    // Vital routes log the response body, so they need a caching wrapper; low-priority routes do
    // not, so we let their (potentially large) response stream straight to the client unbuffered.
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
