package com.tradeprint.product.service.filters;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tradeprint.product.service.exceptions.ApiError;
import jakarta.annotation.PostConstruct;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.PrintWriter;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import lombok.Data;
import lombok.SneakyThrows;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * This filter ensures that each incoming request has a valid X-Correlation-ID header. If the header
 * is missing or blank, it responds with a 400 Bad Request error along with a JSON error message
 * detailing the issue.
 */
@Component
@Data
public class CorrelationIdFilter extends OncePerRequestFilter {

  public static final String X_CORRELATION_ID = "X-Correlation-ID";

  @Value("${cimpress.oauth.security.ignoredRoutesList}")
  private String ignoredRoutesRaw;

  private List<String> ignoredRoutes;

  @PostConstruct
  public void init() {
    this.ignoredRoutes = Arrays.asList(ignoredRoutesRaw.split("\\s*,\\s*"));
  }

  /**
   * Checks the incoming request for the presence of the X-Correlation-ID header. If the header is
   * missing or blank, it returns a 400 Bad Request response with a JSON error message. Otherwise,
   * it proceeds to the next filter in the chain.
   *
   * @param request The ServletRequest object containing the request made by the client.
   * @param response The ServletResponse object used to send the response back to the client.
   * @param chain The FilterChain object that allows the request to proceed to the next filter in
   *     the chain.
   */
  @Override
  @SneakyThrows
  public void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain) {

    String requestUri = request.getRequestURI();

    if (isIgnoredRoute(requestUri)) {
      chain.doFilter(request, response);
      return;
    }
    ObjectMapper mapper = new ObjectMapper();
    String correlationId = request.getHeader(X_CORRELATION_ID);
    if (correlationId == null || correlationId.isBlank()) {
      correlationId = UUID.randomUUID().toString();
    }
    if (correlationId.length() < 8 || correlationId.length() > 256) {
      sendErrorResponse(
          response,
          mapper,
          String.format(
              "Request Header '%s': Invalid value (%s) Minimum length: 8 and Maximum: 256.",
              X_CORRELATION_ID, correlationId));
      return;
    }
    MDC.put("correlationId", correlationId);
    try {
      response.setHeader(X_CORRELATION_ID, correlationId);
      chain.doFilter(request, response);
    } finally {
      MDC.remove(X_CORRELATION_ID);
    }
  }

  @SneakyThrows
  private void sendErrorResponse(
      HttpServletResponse response, ObjectMapper mapper, String message) {
    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
    response.setStatus(HttpStatus.BAD_REQUEST.value());

    ApiError apiError = ApiError.builder().status(HttpStatus.BAD_REQUEST).message(message).build();

    PrintWriter out = response.getWriter();
    out.println(mapper.writeValueAsString(apiError));
    out.flush();
  }

  private boolean isIgnoredRoute(String requestUri) {
    return ignoredRoutes.stream()
        .anyMatch(
            route -> {
              String regex = route.replace("**", ".*");
              return requestUri.matches(regex);
            });
  }
}
