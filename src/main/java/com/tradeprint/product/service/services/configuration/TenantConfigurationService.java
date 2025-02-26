package com.tradeprint.product.service.services.configuration;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tradeprint.product.service.exceptions.TenantConfigurationException;
import com.tradeprint.product.service.models.config.TenantConfiguration;
import com.tradeprint.product.service.utils.aws.AwsSecretManager;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.cache2k.Cache;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.secretsmanager.model.ResourceNotFoundException;

/** Service class for managing configurations related to carts. */
@Service
@Slf4j
@AllArgsConstructor
public class TenantConfigurationService {

  private final Cache<String, TenantConfiguration> tenantConfigCache;
  private final AwsSecretManager awsSecretManager;
  private final ObjectMapper mapper;

  /** Retrieves the configuration for a tenant from cache or AWS Secrets Manager. */
  public TenantConfiguration getTenantConfiguration(String tenant) {
    TenantConfiguration cachedConfig = tenantConfigCache.get(tenant);
    if (cachedConfig != null) {
      return cachedConfig;
    }

    // Fetch from AWS Secrets Manager if not in cache
    try {
      String secretJson = awsSecretManager.getSecrets(tenant);
      if (secretJson == null || secretJson.isEmpty()) {
        throw TenantConfigurationException.missingTenantConfiguration(tenant, "");
      }

      TenantConfiguration tenantConfiguration =
          mapper.readValue(secretJson, TenantConfiguration.class);
      validateTenantConfiguration(tenant, tenantConfiguration);
      tenantConfigCache.put(tenant, tenantConfiguration);
      return tenantConfiguration;

    } catch (JsonProcessingException e) {
      throw TenantConfigurationException.invalidJsonConfiguration(tenant, e.getMessage());

    } catch (ResourceNotFoundException e) {
      throw TenantConfigurationException.missingTenantConfiguration(tenant, e.getMessage());
    } catch (Exception e) {
      throw TenantConfigurationException.unexpectedError(tenant, e.getMessage());
    }
  }

  /** Validates the deserialized TenantConfiguration object */
  private void validateTenantConfiguration(String tenant, TenantConfiguration config) {
    List<String> missingFields =
        Arrays.stream(config.getClass().getDeclaredFields())
            .filter(
                field -> {
                  field.setAccessible(true);
                  try {
                    return field.get(config) == null;
                  } catch (IllegalAccessException e) {
                    return false;
                  }
                })
            .map(Field::getName)
            .collect(Collectors.toList());

    if (!missingFields.isEmpty()) {
      throw TenantConfigurationException.missingTenantFieldConfiguration(
          tenant, String.join(", ", missingFields));
    }
  }
}
