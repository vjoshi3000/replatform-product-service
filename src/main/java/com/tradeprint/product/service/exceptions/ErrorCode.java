package com.tradeprint.product.service.exceptions;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** Represents ErrorCode for exception or error. */
@Getter
@AllArgsConstructor
public enum ErrorCode {
  UNKNOWN_ERROR("UnknownError", 500),
  SERVER_ERROR("ServerError", 500),
  NOT_FOUND("NotFound", 404),
  BAD_REQUEST("BadRequest", 400),
  CONFLICT("Conflict", 409),
  UNAUTHORIZED("Unauthorized", 401),
  UNPROCESSABLE_ENTITY("Unprocessable entity", 422),
  FORBIDDEN("Forbidden", 403),
  TOO_MANY_REQUESTS("TooManyRequests", 429),
  BAD_GATEWAY("BadGateway", 502);
  private final String value;
  private final int code;
}
