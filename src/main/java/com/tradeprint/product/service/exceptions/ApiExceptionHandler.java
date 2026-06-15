package com.tradeprint.product.service.exceptions;

import static com.tradeprint.product.service.exceptions.ErrorCode.BAD_REQUEST;
import static com.tradeprint.product.service.exceptions.ErrorCode.CONFLICT;
import static com.tradeprint.product.service.exceptions.ErrorCode.FORBIDDEN;
import static com.tradeprint.product.service.exceptions.ErrorCode.NOT_FOUND;
import static com.tradeprint.product.service.exceptions.ErrorCode.SERVER_ERROR;
import static com.tradeprint.product.service.exceptions.ErrorCode.UNAUTHORIZED;
import static com.tradeprint.product.service.exceptions.ErrorCode.UNKNOWN_ERROR;
import static com.tradeprint.product.service.exceptions.ErrorCode.UNPROCESSABLE_ENTITY;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import com.tradeprint.product.service.services.SlackNotificationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.converter.HttpMessageNotWritableException;
import org.springframework.util.AntPathMatcher;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Global exception handler for the API, responsible for converting various exceptions into
 * appropriate HTTP responses.
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
@ControllerAdvice
@AllArgsConstructor
@Slf4j
public class ApiExceptionHandler {

  private final SlackNotificationService slackNotificationService;
  private final AntPathMatcher pathMatcher = new AntPathMatcher();

  /** Log format for failed API requests: status code, reason phrase and the error message. */
  private static final String FAILURE_LOG_FORMAT = "API request failed [status={} {}]: {}";

  /**
   * Handles HttpMessageNotReadableException and converts it into a BAD_REQUEST response with a
   * specific error message.
   *
   * @param ex The HttpMessageNotReadableException instance.
   * @return ResponseEntity with the appropriate error response.
   */
  @ExceptionHandler(HttpMessageNotReadableException.class)
  protected ResponseEntity<Object> handleHttpMessageNotReadable(
      HttpMessageNotReadableException ex) {
    Throwable cause = ex.getMostSpecificCause();
    String errorMessage = "Request body does not contain valid JSON." + ex.getMessage();

    if (cause instanceof MismatchedInputException mis) {
      String fieldPath =
          mis.getPath().stream()
              .map(JsonMappingException.Reference::getFieldName)
              .filter(Objects::nonNull)
              .collect(Collectors.joining("."));

      if (fieldPath.isEmpty()) {
        fieldPath = "unknown";
      }
      String targetType =
          mis.getTargetType() != null ? mis.getTargetType().getSimpleName() : "unknown";

      errorMessage =
          String.format(
              "Field '%s' has invalid format or type; expected type '%s'.", fieldPath, targetType);
    }

    if (cause instanceof InvalidFormatException invalidFormatEx
        && !invalidFormatEx.getPath().isEmpty()) {
      String fieldPath =
          invalidFormatEx.getPath().stream()
              .map(ref -> ref.getFieldName())
              .filter(Objects::nonNull)
              .collect(Collectors.joining("."));

      String expectedType = invalidFormatEx.getTargetType().getSimpleName();
      Object invalidValueObj = invalidFormatEx.getValue();
      String receivedValue = String.valueOf(invalidValueObj);
      String receivedType =
          (invalidValueObj != null) ? invalidValueObj.getClass().getSimpleName() : "null";

      errorMessage =
          String.format(
              "Field '%s' expected type '%s' but received '%s' (type: %s).",
              fieldPath, expectedType, receivedValue, receivedType);
    }
    BusinessException malformedJsonEx = new BusinessException(BAD_REQUEST, errorMessage);
    return generateResponseEntityForApiException(malformedJsonEx);
  }

  /**
   * Handles HttpMessageNotWritableException and generates an appropriate API response.
   *
   * @param ex The HttpMessageNotWritableException that was thrown.
   * @return ResponseEntity containing the error response for the exception.
   */
  @ExceptionHandler(HttpMessageNotWritableException.class)
  protected ResponseEntity<Object> handleHttpMessageNotWritable(
      HttpMessageNotWritableException ex) {
    BusinessException malformedJsonEx =
        new BusinessException(BAD_REQUEST, "Error -> " + ex.getMessage());
    return generateResponseEntityForApiException(malformedJsonEx);
  }

  /**
   * Handles MethodArgumentNotValidException and converts it into a BAD_REQUEST response with
   * detailed error messages.
   *
   * @param ex The MethodArgumentNotValidException instance.
   * @return ResponseEntity with the appropriate error response.
   */
  @ExceptionHandler(MethodArgumentNotValidException.class)
  protected ResponseEntity<Object> handleMethodArgumentNotValid(
      MethodArgumentNotValidException ex) {

    Map<String, String> errorMap =
        ex.getBindingResult().getFieldErrors().stream()
            .collect(
                Collectors.toMap(
                    FieldError::getField,
                    error -> {
                      String defaultMessage = error.getDefaultMessage();
                      String fieldName = error.getField();

                      if (defaultMessage != null && defaultMessage.startsWith("must")) {
                        defaultMessage = String.format("%s %s", fieldName, defaultMessage);
                      }

                      if (defaultMessage != null && defaultMessage.endsWith(".")) {
                        defaultMessage = defaultMessage.substring(0, defaultMessage.length() - 1);
                      }

                      if (defaultMessage == null || defaultMessage.isBlank()) {
                        defaultMessage =
                            String.format("Error occurred due to field: %s", fieldName);
                      }

                      return defaultMessage;
                    },
                    (existing, replacement) -> existing));

    // Process global errors (ObjectError) into a list of messages
    List<String> globalErrorMessages =
        ex.getBindingResult().getGlobalErrors().stream()
            .map(
                error -> {
                  String defaultMessage = error.getDefaultMessage();

                  if (defaultMessage != null && defaultMessage.endsWith(".")) {
                    defaultMessage = defaultMessage.substring(0, defaultMessage.length() - 1);
                  }

                  if (defaultMessage == null || defaultMessage.isBlank()) {
                    defaultMessage = "Validation error";
                  }

                  return defaultMessage;
                })
            .collect(Collectors.toList());

    // Combine field errors and global errors into a single error message
    String errorMessage =
        Stream.concat(
                errorMap.entrySet().stream().map(entry -> entry.getKey() + ": " + entry.getValue()),
                globalErrorMessages.stream())
            .collect(Collectors.joining(", "));

    BusinessException malformedJsonEx = new BusinessException(BAD_REQUEST, errorMessage);
    return generateResponseEntityForApiException(malformedJsonEx);
  }

  @ExceptionHandler(ConstraintViolationException.class)
  protected ResponseEntity<Object> handleConstraintViolationExceptions(
      ConstraintViolationException ex) {
    List<String> errors =
        ex.getConstraintViolations().stream()
            .map(
                violation -> {
                  String paramName = violation.getPropertyPath().toString();
                  paramName = paramName.substring(paramName.lastIndexOf('.') + 1);
                  return String.format("Parameter '%s': %s", paramName, violation.getMessage());
                })
            .toList();

    BusinessException validationEx = new BusinessException(BAD_REQUEST, String.join(", ", errors));

    return generateResponseEntityForApiException(validationEx);
  }

  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  protected ResponseEntity<Object> handleMethodArgumentTypeMismatchExceptions(
      MethodArgumentTypeMismatchException ex) {

    String paramName = ex.getName();
    String errorMessage = "";
    if (ex.getRequiredType() != null && ex.getRequiredType().isEnum()) {
      String allowedValues = Arrays.toString(ex.getRequiredType().getEnumConstants());
      errorMessage =
          String.format(
              "Invalid value '%s' for parameter '%s'. Allowed values are: %s",
              ex.getValue(), paramName, allowedValues);
    } else {
      errorMessage =
          String.format(
              "Parameter '%s': Failed to convert value '%s' to required type '%s'",
              paramName,
              ex.getValue(),
              ex.getRequiredType() != null ? ex.getRequiredType().getSimpleName() : "unknown");
    }
    BusinessException typeMismatchEx = new BusinessException(BAD_REQUEST, errorMessage);
    return generateResponseEntityForApiException(typeMismatchEx);
  }

  /**
   * Handles BusinessException and converts it into an appropriate HTTP response.
   *
   * @param businessException The BusinessException instance.
   * @return ResponseEntity with the appropriate error response.
   */
  @ExceptionHandler(value = {BusinessException.class})
  public ResponseEntity<Object> handleApiException(
      BusinessException businessException, WebRequest request) {
    sendSlackNotificationForProductSyncIfNeeded(businessException, request);
    return generateResponseEntityForApiException(businessException, businessException);
  }

  /**
   * Handles RuntimeException and converts it into an appropriate HTTP response.
   *
   * @param runtimeException The RuntimeException instance.
   * @return ResponseEntity with the appropriate error response.
   */
  @ExceptionHandler(value = {RuntimeException.class})
  public ResponseEntity<Object> handleRuntimeException(
      RuntimeException runtimeException, WebRequest request) {
    sendSlackNotificationForProductSyncIfNeeded(runtimeException, request);

    if (runtimeException.getCause() instanceof BusinessException businessCause) {
      return generateResponseEntityForApiException(businessCause, runtimeException);
    }

    if (runtimeException.getCause() instanceof ExecutionException) {
      for (ErrorCode code : ErrorCode.values()) {
        if (runtimeException.getCause().getMessage().contains(code.name())) {
          BusinessException businessException =
              new BusinessException(code, runtimeException.getCause().getCause().getMessage());
          return generateResponseEntityForApiException(businessException, runtimeException);
        }
      }
    }
    BusinessException businessException =
        new BusinessException(SERVER_ERROR, runtimeException.getMessage());
    if (runtimeException.getMessage() == null) {
      businessException =
          new BusinessException(SERVER_ERROR, runtimeException.getCause().getMessage());
    }

    return generateResponseEntityForApiException(businessException, runtimeException);
  }

  /**
   * Generates a ResponseEntity based on the provided BusinessException.
   *
   * @param businessException The BusinessException instance.
   * @return ResponseEntity with the appropriate error response.
   */
  private ResponseEntity<Object> generateResponseEntityForApiException(
      BusinessException businessException) {
    return generateResponseEntityForApiException(businessException, businessException);
  }

  /**
   * Generates a ResponseEntity for the given BusinessException and logs the failure using the
   * original throwable, so 5xx errors retain a meaningful stack trace.
   *
   * @param businessException The BusinessException used to build the response.
   * @param originalException The original throwable to log (carries the real stack trace).
   * @return ResponseEntity with the appropriate error response.
   */
  private ResponseEntity<Object> generateResponseEntityForApiException(
      BusinessException businessException, Throwable originalException) {
    HttpStatus status = mapErrorCodeWithHttpStatus(businessException);
    logApiException(originalException, status);
    ApiError apiError =
        ApiError.builder()
            .details(businessException.getDetails())
            .status(status)
            .message(businessException.getMessage())
            .build();

    if (businessException.getJsonNode() != null) {
      return new ResponseEntity<>(businessException.getJsonNode(), apiError.getStatus());
    }
    return new ResponseEntity<>(apiError, apiError.getStatus());
  }

  /**
   * Logs an API failure at a level and verbosity appropriate to its HTTP status.
   *
   * <ul>
   *   <li><b>404</b> - WARN without a stack trace, so Sentry records it as a warning (an expected
   *       "not found"), not an error.
   *   <li><b>400 / 422</b> - ERROR without a stack trace; these are known client errors whose cause
   *       we already understand, so the trace adds only noise.
   *   <li><b>Everything else</b> (other 4xx and all 5xx) - ERROR with the full stack trace.
   * </ul>
   *
   * @param ex The throwable that caused the failure (may be null).
   * @param status The resolved HTTP status of the response.
   */
  private void logApiException(Throwable ex, HttpStatus status) {
    String message = ex != null ? ex.getMessage() : null;
    int code = status.value();
    if (code == HttpStatus.NOT_FOUND.value()) {
      // Expected "not found": WARN without a stack trace, so Sentry does not flag it as an error.
      log.warn(FAILURE_LOG_FORMAT, code, status.getReasonPhrase(), message);
    } else if (code == HttpStatus.BAD_REQUEST.value()
        || code == HttpStatus.UNPROCESSABLE_ENTITY.value()) {
      // Known client errors: ERROR, but without a stack trace - we already understand the cause.
      log.error(FAILURE_LOG_FORMAT, code, status.getReasonPhrase(), message);
    } else {
      // Every other error (other 4xx and all 5xx): ERROR with the full stack trace.
      log.error(FAILURE_LOG_FORMAT, code, status.getReasonPhrase(), message, ex);
    }
  }

  /**
   * Maps an ErrorCode to its corresponding HttpStatus.
   *
   * @param exception the business exception to map.
   * @return Corresponding HttpStatus.
   */
  private static HttpStatus mapErrorCodeWithHttpStatus(BusinessException exception) {

    ErrorCode errorCode = exception.getErrorCode();
    int statusCode = exception.getStatusCode();

    if (errorCode == BAD_REQUEST || statusCode == 400) {
      exception.setErrorCode(errorCode == null ? BAD_REQUEST : errorCode);
      return HttpStatus.BAD_REQUEST;
    } else if (errorCode == UNAUTHORIZED || statusCode == 401) {
      exception.setErrorCode(errorCode == null ? UNAUTHORIZED : errorCode);
      return HttpStatus.UNAUTHORIZED;
    } else if (errorCode == FORBIDDEN || statusCode == 403) {
      exception.setErrorCode(errorCode == null ? FORBIDDEN : errorCode);
      return HttpStatus.FORBIDDEN;
    } else if (errorCode == NOT_FOUND || statusCode == 404) {
      exception.setErrorCode(errorCode == null ? NOT_FOUND : errorCode);
      return HttpStatus.NOT_FOUND;
    } else if (errorCode == CONFLICT || statusCode == 409) {
      exception.setErrorCode(errorCode == null ? CONFLICT : errorCode);
      return HttpStatus.CONFLICT;
    } else if (errorCode == UNPROCESSABLE_ENTITY || statusCode == 422) {
      exception.setErrorCode(errorCode == null ? UNPROCESSABLE_ENTITY : errorCode);
      return HttpStatus.UNPROCESSABLE_ENTITY;
    } else if (errorCode == SERVER_ERROR || errorCode == UNKNOWN_ERROR || statusCode >= 500) {
      exception.setErrorCode(errorCode == null ? SERVER_ERROR : errorCode);
      return HttpStatus.INTERNAL_SERVER_ERROR;
    } else {
      exception.setErrorCode(errorCode == null ? SERVER_ERROR : errorCode);
      return HttpStatus.INTERNAL_SERVER_ERROR;
    }
  }

  /**
   * Checks if the request path matches the product sync pattern and sends a Slack notification if
   * it does.
   *
   * @param ex The exception that was thrown.
   * @param request The web request.
   */
  private void sendSlackNotificationForProductSyncIfNeeded(Exception ex, WebRequest request) {
    BusinessException bx = null;
    if (ex instanceof BusinessException) {
      bx = (BusinessException) ex;
    }
    if (request instanceof ServletWebRequest) {
      HttpServletRequest servletRequest = ((ServletWebRequest) request).getRequest();
      String uri = servletRequest.getRequestURI();
      String action = request.getParameter("action");
      String correlationId =
          servletRequest.getHeader("X-Correlation-ID"); // Get correlation ID from headers
      String pattern1 = "/v0/tenants/{tenant}/sync/products/{productId}/versions/{version}";
      String pattern2 = "/v0/tenants/{tenant}/sync/legacy-sync/products/{productKey}";
      if (pathMatcher.match(pattern1, uri)) {
        Map<String, String> pathVariables = pathMatcher.extractUriTemplateVariables(pattern1, uri);
        String tenant = pathVariables.get("tenant");
        String productId = pathVariables.get("productId");
        int productVersion;
        try {
          productVersion = Integer.parseInt(pathVariables.get("version"));
        } catch (NumberFormatException nfe) {
          // Handle the conversion error or assign a default value.
          productVersion = 0;
        }
        String slackMessage =
            buildSlackMessageForProductSyncFailure(
                tenant,
                productId,
                productVersion,
                action,
                correlationId,
                ex.getMessage(),
                bx != null
                    ? bx.getDetails()
                    : new Details(
                        "", new ArrayList<>())); // sending empty object if not of business
        slackNotificationService.sendNotification(slackMessage);
      }
      if (pathMatcher.match(pattern2, uri)) {
        Map<String, String> pathVariables = pathMatcher.extractUriTemplateVariables(pattern2, uri);
        String tenant = pathVariables.get("tenant");
        String productKey = pathVariables.get("productKey");
        slackNotificationService.sendLegacySyncFailureNotification(
            tenant, productKey, action, correlationId, ex);
      }
    }
  }

  /**
   * Builds a Slack message using the provided variables. The resulting message will be plain text
   * and wrapped inside triple-backticks.
   *
   * @param tenant Tenant.
   * @param productId Product ID.
   * @param productVersion Product version.
   * @param action Action
   * @param errorMessage Multi-line error message (e.g., stack trace).
   * @return The formatted message ready to send to Slack.
   */
  private static String buildSlackMessageForProductSyncFailure(
      String tenant,
      String productId,
      Integer productVersion,
      String action,
      String correlationId,
      String errorMessage,
      Details details) {
    StringBuilder sb = new StringBuilder();

    sb.append("Prod Sync in Contentful Failed")
        .append("\n\n")
        .append("Tenant: ")
        .append(tenant)
        .append("\n")
        .append("Product Id: ")
        .append(productId)
        .append("\n")
        .append("Action: ")
        .append(action)
        .append("\n")
        .append("Error Message: ")
        .append(errorMessage)
        .append("\n")
        .append("Errors :")
        .append(details != null ? details.getErrors() : "")
        .append("\n");

    return sb.toString();
  }
}
