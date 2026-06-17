package com.tradeprint.product.service.interceptors;

import com.tradeprint.product.service.utils.logger.LoggerConfig;
import com.tradeprint.product.service.utils.logger.LoggingService;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.apache.commons.lang3.RandomStringUtils;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

/** Interceptor to log request/response for all the outgoing http calls. */
@Component
@Slf4j
@RequiredArgsConstructor
public class OkhttpInterceptor implements Interceptor {

  private final LoggingService loggingService;

  /**
   * Intercepts the HTTP request and response for logging purposes.
   *
   * @param chain The interceptor chain that includes the request and allows proceeding with the
   *     request to get the response.
   * @return The intercepted response after logging.
   * @throws IOException If an I/O error occurs while processing the request or response.
   */
  @NotNull
  @Override
  public Response intercept(@NotNull Chain chain) throws IOException {
    long startTime = System.currentTimeMillis();
    Request request = chain.request();
    String requestUrl = request.url().toString();
    // Low-priority outbound calls (e.g. commercetools /categories) skip success logging entirely;
    // only errors are logged below. The request line is suppressed too since success isn't known
    // yet.
    boolean lowPriority = LoggerConfig.isLowPriorityRoute(requestUrl);
    String etag = generateEtag();
    if (!lowPriority) {
      loggingService.log(request, etag);
    }
    Response response = chain.proceed(request);
    long duration = System.currentTimeMillis() - startTime;

    // Successful responses: never log the body (it may be large and is not vital), just the status.
    if (response.code() < 400) {
      if (!lowPriority) {
        loggingService.logResponseStatusOnly(response.code(), etag, duration, requestUrl);
      }
      return response;
    }

    // Error responses (>= 400): always log the body, regardless of method or route.
    ResponseBody responseBody = response.body();
    if (responseBody != null) {
      String responseBodyString = responseBody.string();
      // Since calling responseBody.string() closes the response body,
      // we need to create a new response body and set it back to the response
      ResponseBody newResponseBody =
          ResponseBody.create(
              responseBodyString.getBytes(StandardCharsets.UTF_8), responseBody.contentType());
      response = response.newBuilder().body(newResponseBody).build();
      loggingService.log(responseBodyString, response.code(), etag, duration, requestUrl);
    } else {
      loggingService.log(null, response.code(), etag, duration, requestUrl);
    }
    return response;
  }

  private String generateEtag() {
    return RandomStringUtils.random(16, true, false).toLowerCase();
  }
}
