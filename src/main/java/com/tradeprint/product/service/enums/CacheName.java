package com.tradeprint.product.service.enums;

/** Enum to register all local cache name. */
public enum CacheName {
  /*Tenant config cache */
  TENANT_CONFIGURATION("tenantConfiguration"),
  /*Ctools token cache */
  TENANT_COMMERCETOOLS_TOKEN("tenantCommercetoolToken"),
  /*Backbone token cache*/
  TENANT_BACKBONE_TOKEN("tenantBackboneToken");

  private String cacheName;

  /**
   * Constructor to initialize the {@code CacheName} with its corresponding cache name.
   *
   * @param cacheName The string representation of the cache name.
   */
  CacheName(String cacheName) {
    this.cacheName = cacheName;
  }

  /**
   * Gets the string representation of the cache name.
   *
   * @return The name of the cache as a string.
   */
  public String getCacheName() {
    return cacheName;
  }
}
