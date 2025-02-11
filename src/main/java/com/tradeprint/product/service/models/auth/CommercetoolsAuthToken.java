package com.tradeprint.product.service.models.auth;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/** Represents a commercetools auth token response . */
@Data
public class CommercetoolsAuthToken {
  @JsonProperty("access_token")
  private String accessToken;

  @JsonProperty("expires_in")
  private Long expiresIn;

  @JsonProperty("token_type")
  private String tokenType;

  @JsonProperty("scope")
  private String scope;
}
