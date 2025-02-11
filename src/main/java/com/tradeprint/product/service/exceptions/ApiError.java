package com.tradeprint.product.service.exceptions;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Data;
import org.springframework.http.HttpStatus;

/** Represents an API error response. */
@Data
@Builder
@JsonInclude(Include.NON_NULL)
public class ApiError {
  private HttpStatus status;
  private String message;
  private Details details;
  private final String timestamp = LocalDateTime.now().toString();
}
