package com.tradeprint.product.service.exceptions;

import static com.tradeprint.product.service.exceptions.ErrorCode.BAD_REQUEST;
import static com.tradeprint.product.service.exceptions.ErrorCode.CONFLICT;
import static com.tradeprint.product.service.exceptions.ErrorCode.FORBIDDEN;
import static com.tradeprint.product.service.exceptions.ErrorCode.NOT_FOUND;
import static com.tradeprint.product.service.exceptions.ErrorCode.SERVER_ERROR;
import static com.tradeprint.product.service.exceptions.ErrorCode.UNAUTHORIZED;
import static com.tradeprint.product.service.exceptions.ErrorCode.UNKNOWN_ERROR;
import static com.tradeprint.product.service.exceptions.ErrorCode.UNPROCESSABLE_ENTITY;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.stream.Collectors;

import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.converter.HttpMessageNotWritableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Global exception handler for the API, responsible for converting various exceptions into
 * appropriate HTTP responses.
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
@ControllerAdvice
@Slf4j
public class ApiExceptionHandler {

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
    log.error("Exception caught during processing", ex);
    BusinessException malformedJsonEx =
        new BusinessException(
            BAD_REQUEST, "Request body does not contain valid JSON." + ex.getMessage());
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
    log.error("Exception caught during processing", ex);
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
    log.error("Exception caught during processing", ex);

    Map<String, String> errorMap =
        ex.getBindingResult().getAllErrors().stream()
            .filter(error -> error instanceof FieldError)
            .map(error -> (FieldError) error)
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
                    (existing, replacement) ->
                        existing // If duplicate field errors exist, keep the first one
                    ));

    // Convert the map to a formatted string: "field1: message1, field2: message2"
    String errorMessage =
        errorMap.entrySet().stream()
            .map(entry -> entry.getKey() + ": " + entry.getValue())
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
    String errorMessage = String.format(
            "Parameter '%s': Failed to convert value '%s' to required type '%s'",
            paramName,
            ex.getValue(),
            ex.getRequiredType() != null ? ex.getRequiredType().getSimpleName() : "unknown"
    );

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
  public ResponseEntity<Object> handleApiException(BusinessException businessException) {
    log.error("Exception caught during processing", businessException);
    return generateResponseEntityForApiException(businessException);
  }

  /**
   * Handles RuntimeException and converts it into an appropriate HTTP response.
   *
   * @param runtimeException The RuntimeException instance.
   * @return ResponseEntity with the appropriate error response.
   */
  @ExceptionHandler(value = {RuntimeException.class})
  public ResponseEntity<Object> handleRuntimeException(RuntimeException runtimeException) {
    log.error("Exception caught during processing", runtimeException);

    if (runtimeException.getCause() instanceof BusinessException) {
      generateResponseEntityForApiException((BusinessException) runtimeException.getCause());
    }

    if (runtimeException.getCause() instanceof ExecutionException) {
      for (ErrorCode code : ErrorCode.values()) {
        if (runtimeException.getCause().getMessage().contains(code.name())) {
          BusinessException businessException =
              new BusinessException(code, runtimeException.getCause().getCause().getMessage());
          return generateResponseEntityForApiException(businessException);
        }
      }
    }
    BusinessException businessException =
        new BusinessException(SERVER_ERROR, runtimeException.getMessage());
    if (runtimeException.getMessage() == null) {
      businessException =
          new BusinessException(SERVER_ERROR, runtimeException.getCause().getMessage());
    }

    return generateResponseEntityForApiException(businessException);
  }

  /**
   * Generates a ResponseEntity based on the provided BusinessException.
   *
   * @param businessException The BusinessException instance.
   * @return ResponseEntity with the appropriate error response.
   */
  private ResponseEntity<Object> generateResponseEntityForApiException(
      BusinessException businessException) {
    HttpStatus status = mapErrorCodeWithHttpStatus(businessException);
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
}
