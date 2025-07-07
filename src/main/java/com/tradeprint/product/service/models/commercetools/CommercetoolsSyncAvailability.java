package com.tradeprint.product.service.models.commercetools;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommercetoolsSyncAvailability {
  @JsonProperty("productKey")
  private String productKey;

  @JsonProperty("syncEnabled")
  private Boolean syncEnabled;

  @JsonProperty("mcpSku")
  private String mcpSku;

  @JsonProperty("availableCurrentVersion")
  private String availableCurrentVersion;

  @JsonProperty("staged")
  private VersionStatus staged;

  @JsonProperty("current")
  private VersionStatus current;

  @Data
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class VersionStatus {

    @JsonProperty("status")
    private String status;

    @JsonProperty("presentVersion")
    private String presentVersion;
  }
}
