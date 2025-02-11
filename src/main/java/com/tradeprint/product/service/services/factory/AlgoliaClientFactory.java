package com.tradeprint.product.service.services.factory;

import com.algolia.api.SearchClient;
import com.tradeprint.product.service.models.config.TenantConfiguration;
import com.tradeprint.product.service.services.configuration.TenantConfigurationService;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AlgoliaClientFactory {

  private final TenantConfigurationService configurationService;
  private final ConcurrentHashMap<String, SearchClient> searchClientCache =
      new ConcurrentHashMap<>();

  public SearchClient getClient(String tenant) {
    return searchClientCache.computeIfAbsent(
        tenant,
        t -> {
          TenantConfiguration config = configurationService.getTenantConfiguration(t);
          return new SearchClient(config.getAlgoliaApplicationId(), config.getAlgoliaApiKey());
        });
  }

  public String getIndexName(String tenant) {
    return configurationService.getTenantConfiguration(tenant).getAlgoliaIndexName();
  }
}
