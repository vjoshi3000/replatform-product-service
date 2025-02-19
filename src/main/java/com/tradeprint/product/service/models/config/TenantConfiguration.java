package com.tradeprint.product.service.models.config;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Represents configuration attributes related to a tenant. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TenantConfiguration {
  // Ctools Related Configuration for a tenant
  private String ctoolsProjectKey;
  private String ctoolsClientId;
  private String ctoolsSecret;

  // Contentful Related Configuration for a tenant
  private String contentfulApiKey;
  private String contentfulSpaceId;
  private String contentfulEnvironment;
  private String contentfulToken;

  // Algolia Related Configuration for a tenant
  private String algoliaIndexName;
  private String algoliaApplicationId;
  private String algoliaApiKey;
}
