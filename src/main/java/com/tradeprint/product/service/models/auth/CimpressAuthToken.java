package com.tradeprint.product.service.models.auth;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/** Represents a cimpress auth token response . */
@Data
public class CimpressAuthToken {

  @JsonProperty("access_token")
  private String accessToken;

  @JsonProperty("expires_in")
  private Long expiresIn;

  @JsonProperty("token_type")
  private String tokenType;
}
