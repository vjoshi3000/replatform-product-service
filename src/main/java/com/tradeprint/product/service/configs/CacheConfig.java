package com.tradeprint.product.service.configs;

import static com.tradeprint.product.service.enums.CacheName.TENANT_COMMERCETOOLS_TOKEN;
import static com.tradeprint.product.service.enums.CacheName.TENANT_CONFIGURATION;
import static com.tradeprint.product.service.enums.CacheName.TENANT_BACKBONE_TOKEN;

import com.tradeprint.product.service.models.config.TenantConfiguration;
import java.util.concurrent.TimeUnit;
import org.cache2k.Cache;
import org.cache2k.Cache2kBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Configuration class for defining various caches using Cache2k. */
@Configuration
public class CacheConfig {

  /**
   * Configures and provides a cache for storing product service configurations.
   *
   * @return Cache instance for storing Configuration objects related to carts.
   */
  @Bean
  public Cache<String, TenantConfiguration> tenantConfigurationCache() {
    return new Cache2kBuilder<String, TenantConfiguration>() {}.name(
            TENANT_CONFIGURATION.getCacheName())
        .eternal(true) // Entries never expire
        .entryCapacity(1000)
        .refreshAhead(false)
        .build();
  }

  /**
   * Configures and provides a cache for storing CommerceTools tokens associated with tenants.
   *
   * @return Cache instance for storing CommerceTool tokens.
   */
  @Bean
  public Cache<String, String> tenantCommercetoolTokenCache() {
    return new Cache2kBuilder<String, String>() {}.name(TENANT_COMMERCETOOLS_TOKEN.getCacheName())
        .expireAfterWrite(24, TimeUnit.HOURS)
        .entryCapacity(1000)
        .refreshAhead(false)
        .build();
  }

  /**
   * Configures and provides a cache for storing Backbone tokens associated with tenants.
   *
   * @return Cache instance for storing CommerceTool tokens.
   */
  @Bean
  public Cache<String, String> tenantBackboneTokenCache() {
    return new Cache2kBuilder<String, String>() {}.name(TENANT_BACKBONE_TOKEN.getCacheName())
            .expireAfterWrite(12, TimeUnit.HOURS)
            .entryCapacity(1000)
            .refreshAhead(false)
            .build();
  }
}
