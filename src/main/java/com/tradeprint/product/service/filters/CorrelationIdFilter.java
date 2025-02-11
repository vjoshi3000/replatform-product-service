package com.tradeprint.product.service.filters;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tradeprint.product.service.exceptions.ApiError;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.PrintWriter;
import lombok.Data;
import lombok.SneakyThrows;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * This filter ensures that each incoming request has a valid X-Correlation-ID header. If the header
 * is missing or blank, it responds with a 400 Bad Request error along with a JSON error message
 * detailing the issue.
 */
@Component
@Data
public class CorrelationIdFilter implements Filter {

  public static final String X_Correlation_ID = "X-Correlation-ID";
  private String correlationId;

  /**
   * Checks the incoming request for the presence of the X-Correlation-ID header. If the header is
   * missing or blank, it returns a 400 Bad Request response with a JSON error message. Otherwise,
   * it proceeds to the next filter in the chain.
   *
   * @param servletRequest The ServletRequest object containing the request made by the client.
   * @param servletResponse The ServletResponse object used to send the response back to the client.
   * @param chain The FilterChain object that allows the request to proceed to the next filter in
   *     the chain.
   */
  @Override
  @SneakyThrows
  public void doFilter(
      ServletRequest servletRequest, ServletResponse servletResponse, FilterChain chain) {
    HttpServletRequest request = (HttpServletRequest) servletRequest;
    HttpServletResponse response = (HttpServletResponse) servletResponse;

    ObjectMapper mapper = new ObjectMapper();
    String correlationId = request.getHeader(X_Correlation_ID);

    if (request.getRequestURI().startsWith("/api")
        && (correlationId == null || correlationId.isBlank())) {
      response.setContentType("application/json");
      response.setStatus(HttpStatus.BAD_REQUEST.value());

      ApiError apiError =
          ApiError.builder()
              .status(HttpStatus.BAD_REQUEST)
              .message(
                  String.format(
                      "Required: request header \"%s\" field is not present", X_Correlation_ID))
              .build();

      PrintWriter out = response.getWriter();
      out.println(mapper.writeValueAsString(apiError));
      out.flush();
    } else if (request.getRequestURI().startsWith("/api")
        && (correlationId.length() < 8 || correlationId.length() > 256)) {
      ApiError apiError =
          ApiError.builder()
              .status(HttpStatus.BAD_REQUEST)
              .message(
                  String.format(
                      "Invalid %s -> (%s) Minimum length: 8 and Maximum: 256",
                      X_Correlation_ID, correlationId))
              .build();

      response.setContentType("application/json");
      response.setStatus(HttpStatus.BAD_REQUEST.value());
      PrintWriter out = response.getWriter();
      out.println(mapper.writeValueAsString(apiError));
      out.flush();
    } else {
      this.correlationId = correlationId;
      response.setHeader(X_Correlation_ID, correlationId);
      chain.doFilter(request, response);
    }
  }
}
