package com.tradeprint.product.service.models.commercetools;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommercetoolsSyncAvailability {
  private String productKey;
  private Boolean syncEnabled;
  private String mcpSku;
  private String availableCurrentVersion;
  private VersionStatus staged;
  private VersionStatus current;

  @Data
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class VersionStatus {
    private String status;
    private String presentVersion;
  }
}
