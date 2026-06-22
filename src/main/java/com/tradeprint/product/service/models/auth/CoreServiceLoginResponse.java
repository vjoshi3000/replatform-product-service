package com.tradeprint.product.service.models.auth;

import lombok.Data;

/** Represents the response returned by the core-service {@code /login} endpoint. */
@Data
public class CoreServiceLoginResponse {
  private String type;
  private String message;
  private boolean success;
  private LoginData data;
  private String baseUrl;

  /** Payload carrying the issued token and its timing metadata. */
  @Data
  public static class LoginData {
    private String token;
    private DateTimeInfo currentDateTime;
    private ExpiryDateTimeInfo expiryDateTime;
  }

  /** Timestamp information for the moment the token was issued. */
  @Data
  public static class DateTimeInfo {
    private String timestamp;
    private Long milliseconds;
  }

  /** Timestamp information for when the token expires. */
  @Data
  public static class ExpiryDateTimeInfo {
    private Integer hours;
    private String timestamp;
    private Long milliseconds;
  }
}
