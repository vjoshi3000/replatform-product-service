package com.tradeprint.product.service.enums;

import lombok.Getter;

/** Service name enums. */
@Getter
public enum ServiceNames {
  PRODUCT_CONFIGURATION_SERVICE("Product Configuration Service"),
  WEBSITE_PRICING_SERVICE("Website Pricing Service"),
  ALGOLIA_INDEXING_SERVICE("Algolia Indexing Service"),
  CONTENTFUL_SERVICE("Contentful Service"),
  TENANT_CONFIGURATION_SERVICE("Tenant Configuration Service"),
  EDO_SERVICE("EDO Service"),
  LAMBDA_SERVICE("Lambda Service");
  public final String serviceName;

  ServiceNames(String serviceName) {
    this.serviceName = serviceName;
  }
}
