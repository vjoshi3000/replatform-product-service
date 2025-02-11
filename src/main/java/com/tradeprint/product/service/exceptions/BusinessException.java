package com.tradeprint.product.service.exceptions;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** Custom exception class for handling business logic errors in the application. */
@Data
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class BusinessException extends RuntimeException {
  private ErrorCode errorCode;
  private Details details;
  private JsonNode jsonNode;
  private int statusCode;

  /**
   * Constructs a BusinessException with a message.
   *
   * @param message The error message.
   */
  public BusinessException(String message) {
    super(message);
  }

  /**
   * Constructs a BusinessException with an ErrorCode and message.
   *
   * @param errorCode The ErrorCode associated with the exception.
   * @param message The error message.
   */
  public BusinessException(ErrorCode errorCode, String message) {
    super(message);
    this.errorCode = errorCode;
  }

  /**
   * Constructs a BusinessException with an ErrorCode, message, and additional JSON data.
   *
   * @param errorCode The ErrorCode associated with the exception.
   * @param message The error message.
   * @param jsonNode Additional JSON data related to the exception.
   */
  public BusinessException(ErrorCode errorCode, String message, JsonNode jsonNode) {
    super(message);
    this.errorCode = errorCode;
    this.jsonNode = jsonNode;
  }

  /**
   * Constructs a BusinessException with an ErrorCode, message, and details.
   *
   * @param errorCode The ErrorCode associated with the exception.
   * @param message The error message.
   * @param details Additional details related to the exception.
   */
  public BusinessException(ErrorCode errorCode, String message, Details details) {
    super(message);
    this.errorCode = errorCode;
    this.details = details;
  }

  /**
   * Constructs a BusinessException with an statysCode and message.
   *
   * @param statusCode error code for the exception.
   * @param message error message.
   */
  public BusinessException(int statusCode, String message) {
    super(message);
    this.statusCode = statusCode;
  }
}
