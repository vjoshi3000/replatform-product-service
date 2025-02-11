package com.tradeprint.product.service.interceptors;

import com.tradeprint.product.service.filters.CorrelationIdFilter;
import java.io.IOException;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;
import org.jetbrains.annotations.NotNull;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;

/**
 * A service that implements the Interceptor interface to add a correlation ID to outgoing HTTP
 * requests. This interceptor ensures that each outgoing HTTP request includes a correlation ID
 * header. The correlation ID is retrieved from CorrelationIdFilter and added to the request header.
 * This class is set with the highest precedence to run before other interceptors.
 */
@Service
@Order(Ordered.HIGHEST_PRECEDENCE)
@AllArgsConstructor
@Slf4j
public class OutgoingRequestCorrelationIdInterceptor implements Interceptor {

  private CorrelationIdFilter correlationIdFilter;

  /**
   * Intercepts an HTTP request and adds a correlation ID header to it.
   *
   * @param chain the chain of interceptors that the request will pass through
   * @return the response from the server after proceeding with the modified request
   * @throws IOException if there is an error during the request or response processing
   */
  @NotNull
  @Override
  public Response intercept(@NotNull Chain chain) throws IOException {
    Request request = chain.request();

    String correlationID = correlationIdFilter.getCorrelationId();

    if (correlationID == null) {
      log.info("Unexpected behaviour occurred while calling " + request.url() + request.method());
      correlationID = UUID.randomUUID().toString();
      log.info(
          "Correlation ID " + correlationID + " assigned to " + request.url() + request.method());
    }

    Request requestWithCorrelationId =
        request.newBuilder().addHeader(CorrelationIdFilter.X_Correlation_ID, correlationID).build();

    return chain.proceed(requestWithCorrelationId);
  }
}
