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
  private String contentfulSpaceId;
  private String contentfulEnvironment;
  private String contentfulCmaToken;
  private String contentfulCdaToken;

  // Algolia Related Configuration for a tenant
  private String algoliaIndexName;
  private String algoliaApplicationId;
  private String algoliaApiKey;

  // Backbone related configuration
  private String backboneWorkspace;
  private String backboneWorkspaceEnv;
  private String backboneClientId;
  private String backboneClientSecret;

  private String sitemapSecret;

  // Recommender replated configuration
  private String recommenderBaseUrl;

  private String contentfulSyncUserId;
}
