package com.tradeprint.product.service.clients;

import com.contentful.java.cda.CDAClient;
import com.contentful.java.cma.CMAClient;
import com.tradeprint.product.service.models.config.TenantConfiguration;
import com.tradeprint.product.service.services.configuration.TenantConfigurationService;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ContentfulClientProvider {

  private final TenantConfigurationService tenantConfigurationService;
  private final Map<String, CDAClient> cdaCache = new ConcurrentHashMap<>();
  private final Map<String, CMAClient> cmaCache = new ConcurrentHashMap<>();

  public CDAClient getDeliveryClient(String tenant) {
    return cdaCache.computeIfAbsent(tenant, this::createCdaClient);
  }

  public CMAClient getManagementClient(String tenant) {
    return cmaCache.computeIfAbsent(tenant, this::createCmaClient);
  }

  private CMAClient createCmaClient(String tenant) {
    TenantConfiguration tenantConfiguration =
        tenantConfigurationService.getTenantConfiguration(tenant);

    return new CMAClient.Builder()
        .setSpaceId(tenantConfiguration.getContentfulSpaceId())
        .setAccessToken(tenantConfiguration.getContentfulCmaToken())
        .setEnvironmentId(tenantConfiguration.getContentfulEnvironment())
        .build();
  }

  private CDAClient createCdaClient(String tenant) {
    TenantConfiguration tenantConfiguration =
        tenantConfigurationService.getTenantConfiguration(tenant);

    return CDAClient.builder()
        .setSpace(tenantConfiguration.getContentfulSpaceId())
        .setEnvironment(tenantConfiguration.getContentfulEnvironment())
        .setToken(tenantConfiguration.getContentfulCdaToken())
        .build();
  }
}
