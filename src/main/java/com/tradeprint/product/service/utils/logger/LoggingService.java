package com.tradeprint.product.service.utils.logger;

import static com.tradeprint.product.service.constant.CommonConstant.START_TIME;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Request;
import okio.Buffer;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/** LoggingService to log request and response across the project. */
@Slf4j
@Component
public class LoggingService {

  /**
   * Dedicated, reusable mapper for log sanitization only. Kept separate from the application's
   * shared bean so log formatting never interacts with custom (de)serializers.
   */
  private static final ObjectMapper LOG_MAPPER = new ObjectMapper();

  /** Field names (compared case-insensitively) whose values are masked before logging. */
  private static final Set<String> SENSITIVE_FIELDS =
      Set.of(
          "access_token", "client_secret", "refresh_token", "authorization", "password", "secret");

  /**
   * Linear-time masker for the paths where we deliberately skip full JSON parsing (oversized or
   * non-JSON bodies). Matches {@code "field": "value"} for any sensitive field and replaces the
   * string value with {@code "masked"}. Uses {@code "[^"]*"} (no nested quantifier) to avoid
   * catastrophic backtracking on large inputs.
   */
  private static final Pattern SENSITIVE_RAW_PATTERN =
      Pattern.compile(
          "(?i)(\"(?:access_token|client_secret|refresh_token|authorization|password|secret)\""
              + "\\s*:\\s*)\"[^\"]*\"");

  /**
   * Logs the start of an incoming request (method + URI). Bodies are not logged here because they
   * have not been read yet at this point in the request lifecycle.
   *
   * @param req The HttpServletRequest to log.
   */
  public void log(HttpServletRequest req) {
    log.info(
        "Request  || PRODUCT-SERVICE  || {} || {}",
        String.format("%-6s", req.getMethod()),
        req.getRequestURI());
  }

  /**
   * Logs an incoming response without its body. Used for GET/HEAD requests where the response body
   * may be large and is not useful to log in full.
   *
   * @param req The originating HttpServletRequest.
   * @param res The HttpServletResponse being returned.
   */
  public void log(HttpServletRequest req, HttpServletResponse res) {
    log.info(
        "Response || PRODUCT-SERVICE  || {} || {} || {} || {}",
        String.format("%-6s", req.getMethod()),
        String.format("%-7s", elapsedMillis(req) + "ms"),
        req.getRequestURI(),
        res.getStatus());
  }

  /**
   * Logs an incoming response together with the request and response bodies. Used for write methods
   * (POST/PUT/PATCH/DELETE), covering both successful and error responses.
   *
   * <p>Runs on the dedicated {@code loggingTaskExecutor} so the JSON sanitization/serialization
   * never blocks the request thread (and therefore never delays the response being flushed to the
   * client). All servlet state must therefore be read by the caller <em>before</em> invoking this
   * method and passed in as plain values/bytes — the {@link HttpServletRequest}/{@link
   * HttpServletResponse} are recycled by the container once the request completes.
   *
   * @param method The HTTP method.
   * @param uri The request URI.
   * @param status The HTTP response status.
   * @param elapsedMs The request duration in milliseconds (measured on the request thread).
   * @param requestBytes The raw request body bytes (may be null/empty).
   * @param responseBytes The raw response body bytes, or {@code null} when not captured.
   * @param logResponseBody Whether the response body was meant to be logged (vital route or error).
   */
  @Async("loggingTaskExecutor")
  public void logResponse(
      String method,
      String uri,
      int status,
      long elapsedMs,
      byte[] requestBytes,
      byte[] responseBytes,
      boolean logResponseBody) {
    String responseBodyText;
    if (!logResponseBody) {
      // Successful low-priority route: body intentionally skipped to keep log volume down.
      responseBodyText = "not-logged (low-priority success)";
    } else if (responseBytes == null) {
      // Vital-route/error body we wanted to log but did not buffer (e.g. low-priority error, whose
      // body the response wrapper skips); the error itself is logged by ApiExceptionHandler.
      responseBodyText = "not-logged (see exception log)";
    } else {
      responseBodyText = prepareBody(bytesToString(responseBytes));
    }
    log.info(
        "Response || PRODUCT-SERVICE  || {} || {} || {} || {}"
            + " || Request Body : {} || Response Body: {}",
        String.format("%-6s", method),
        String.format("%-7s", elapsedMs + "ms"),
        uri,
        status,
        prepareBody(bytesToString(requestBytes)),
        responseBodyText);
  }

  private String bytesToString(byte[] bytes) {
    return bytes == null ? "" : new String(bytes, StandardCharsets.UTF_8);
  }

  /**
   * Logs an outgoing (OkHttp) request and its body.
   *
   * @param req The OkHttp Request to log.
   * @param etag Correlation tag linking this request to its response log line.
   */
  public void log(Request req, String etag) {
    try {
      String body = "";
      if (req.body() != null) {
        Buffer buffer = new Buffer();
        req.body().writeTo(buffer);
        body = prepareBody(buffer.readUtf8());
      }
      log.info(
          "Request  || {} || {} || {} || {}",
          etag,
          String.format("%-6s", req.method()),
          req.url(),
          body);
    } catch (IOException exception) {
      log.error("Request  || {} || failed to read request body: {}", etag, exception.getMessage());
    }
  }

  /**
   * Logs an outgoing (OkHttp) response with its body. Used for write methods.
   *
   * @param body The raw response body (may be null).
   * @param status The HTTP status code.
   * @param etag Correlation tag linking this response to its request log line.
   * @param duration Round-trip duration in milliseconds.
   * @param requestUrl The URL that was called.
   */
  public void log(String body, int status, String etag, Long duration, String requestUrl) {
    log.info(
        "Response || {} || {}|| {} || {} || {}",
        etag,
        String.format("%-7s", duration + "ms"),
        requestUrl,
        status,
        prepareBody(body));
  }

  /**
   * Logs an outgoing (OkHttp) response status only, without logging the body. Used for successful
   * outbound responses, whose bodies are intentionally not logged to keep log volume down.
   *
   * @param status The HTTP status code.
   * @param etag Correlation tag linking this response to its request log line.
   * @param duration Round-trip duration in milliseconds.
   * @param requestUrl The URL that was called.
   */
  public void logResponseStatusOnly(int status, String etag, Long duration, String requestUrl) {
    log.info(
        "Response || {} || {}|| {} || {} || body-not-logged (success)",
        etag,
        String.format("%-7s", duration + "ms"),
        requestUrl,
        status);
  }

  /**
   * Prepares a body for logging: parses JSON, masks sensitive fields, drops null fields and
   * truncates oversized payloads. Non-JSON bodies are logged as-is (truncated).
   *
   * @param rawBody The raw body string.
   * @return A sanitized, log-safe representation of the body.
   */
  public String prepareBody(String rawBody) {
    if (rawBody == null || rawBody.isBlank()) {
      return "";
    }
    // Oversized payloads are masked with a cheap linear pass and truncated, skipping the full
    // parse + recursive sanitize + re-serialize a tree would require. Only ~MAX_BODY_LOG_LENGTH
    // chars are ever logged anyway, so building the whole tree just to discard it is pure waste.
    if (rawBody.length() > LoggerConfig.MAX_BODY_PARSE_LENGTH) {
      return truncate(maskSensitiveRaw(rawBody));
    }
    try {
      JsonNode node = LOG_MAPPER.readTree(rawBody);
      sanitize(node);
      return truncate(LOG_MAPPER.writeValueAsString(node));
    } catch (JsonProcessingException exception) {
      // Not valid JSON (e.g. plain text or HTML error page): mask sensitive values, log truncated.
      return truncate(maskSensitiveRaw(rawBody));
    }
  }

  /** Masks sensitive string fields without parsing, for the oversized/non-JSON logging paths. */
  private String maskSensitiveRaw(String raw) {
    return SENSITIVE_RAW_PATTERN.matcher(raw).replaceAll("$1\"masked\"");
  }

  /**
   * Recursively masks sensitive fields and removes null-valued fields from a JSON tree, in place.
   *
   * @param node The JSON node to sanitize.
   */
  private void sanitize(JsonNode node) {
    if (node == null) {
      return;
    }
    if (node.isObject()) {
      ObjectNode objectNode = (ObjectNode) node;
      List<String> fieldsToRemove = new ArrayList<>();
      List<String> fieldsToMask = new ArrayList<>();
      Iterator<Map.Entry<String, JsonNode>> fields = objectNode.fields();
      while (fields.hasNext()) {
        Map.Entry<String, JsonNode> entry = fields.next();
        JsonNode value = entry.getValue();
        if (value == null || value.isNull()) {
          fieldsToRemove.add(entry.getKey());
        } else if (SENSITIVE_FIELDS.contains(entry.getKey().toLowerCase())) {
          fieldsToMask.add(entry.getKey());
        } else {
          sanitize(value);
        }
      }
      fieldsToRemove.forEach(objectNode::remove);
      fieldsToMask.forEach(field -> objectNode.put(field, "masked"));
    } else if (node.isArray()) {
      node.forEach(this::sanitize);
    }
  }

  private String truncate(String value) {
    if (value == null) {
      return "";
    }
    if (value.length() <= LoggerConfig.MAX_BODY_LOG_LENGTH) {
      return value;
    }
    return value.substring(0, LoggerConfig.MAX_BODY_LOG_LENGTH)
        + "...[truncated "
        + (value.length() - LoggerConfig.MAX_BODY_LOG_LENGTH)
        + " chars]";
  }

  private long elapsedMillis(HttpServletRequest req) {
    Object start = req.getAttribute(START_TIME);
    if (start instanceof Long startTime) {
      return System.currentTimeMillis() - startTime;
    }
    return 0L;
  }
}
