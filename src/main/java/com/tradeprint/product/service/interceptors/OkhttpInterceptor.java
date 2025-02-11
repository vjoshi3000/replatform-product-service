package com.tradeprint.product.service.interceptors;

import com.tradeprint.product.service.utils.logger.LoggingService;
import java.io.IOException;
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
public class OkhttpInterceptor implements Interceptor {
  private final LoggingService loggingService;

  public OkhttpInterceptor(LoggingService loggingService) {
    this.loggingService = loggingService;
  }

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
    long start = System.currentTimeMillis();
    Request request = chain.request();
    String eTag = RandomStringUtils.random(16, true, false).toLowerCase();
    this.loggingService.log(request, eTag);
    Response response = chain.proceed(request);
    long end = System.currentTimeMillis();
    ResponseBody responseBody = response.body();

    if (responseBody != null) {
      String responseBodyString = responseBody.string();
      // Since calling responseBody.string() closes the response body,
      // we need to create a new response body and set it back to the response
      response =
          response
              .newBuilder()
              .body(ResponseBody.create(responseBody.contentType(), responseBodyString.getBytes()))
              .build();
      log.info("Response Body before calling logging service" + responseBodyString);
      loggingService.log(
          responseBodyString, response.code(), eTag, end - start, request.url().toString());
    } else {
      loggingService.log(null, response.code(), eTag, request.url().toString(), end - start);
    }
    return response;
  }
}
