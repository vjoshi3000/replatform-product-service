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
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.RequestContextFilter;
import org.springframework.web.servlet.HandlerExecutionChain;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/**
 * A filter that checks whether a given HTTP request's path is handled by any registered handlers.
 * If no handler is found, it returns a 404 error response with a JSON body detailing the error.
 */
@Component
@Slf4j
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RoutesHandlerFilter extends RequestContextFilter {

  @Autowired private RequestMappingHandlerMapping requestMappingHandlerMapping;

  @Value("${cimpress.oauth.security.ignoredRoutesList}")
  private String ignoredRoutesRaw;

  private List<String> ignoredRoutes;

  @PostConstruct
  public void init() {
    this.ignoredRoutes = Arrays.asList(ignoredRoutesRaw.split("\\s*,\\s*"));
  }

  /**
   * Filters the incoming request and checks if it has a handler mapped to it. If no handler is
   * found, a 404 error response is generated and sent to the client. If a handler is found, the
   * request is passed along the filter chain.
   *
   * @param request the {@link HttpServletRequest} object that contains the request data
   * @param response the {@link HttpServletResponse} object used to send the response data
   * @param filterChain the {@link FilterChain} used to pass the request and response to the next
   *     filter in the chain
   * @throws java.io.IOException if an input or output error occurs while processing the request or
   *     response
   */
  @Override
  @SneakyThrows
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) {

    ObjectMapper mapper = new ObjectMapper();
    HandlerExecutionChain handlerExecutionChain = requestMappingHandlerMapping.getHandler(request);

    if (handlerExecutionChain == null && !isIgnoredRoute(request.getRequestURI())) {
      ApiError apiError =
          ApiError.builder()
              .status(HttpStatus.NOT_FOUND)
              .message(
                  String.format(
                      "The specified path '%s' does not exist for the requested service. "
                          + "Please verify the path and try again",
                      request.getRequestURI()))
              .build();

      log.info(apiError.toString());
      response.setStatus(HttpStatus.NOT_FOUND.value());
      response.setContentType("application/json");
      PrintWriter out = response.getWriter();
      out.println(mapper.writeValueAsString(apiError));
      out.flush();
      return;
    }

    filterChain.doFilter(request, response);
  }

  private boolean isIgnoredRoute(String requestUri) {
    return ignoredRoutes.stream()
        .anyMatch(
            route -> {
              String regex =
                  route.replace("**", ".*"); // Convert "/v0/tenants/**" -> "/v0/tenants/.*"
              return requestUri.matches(regex);
            });
  }
}
