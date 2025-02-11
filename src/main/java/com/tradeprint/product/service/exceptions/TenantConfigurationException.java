package com.tradeprint.product.service.exceptions;

import static com.tradeprint.product.service.enums.ServiceNames.TENANT_CONFIGURATION_SERVICE;

import java.util.List;

public class TenantConfigurationException extends BusinessException {

  private TenantConfigurationException(ErrorCode errorCode, String message) {
    super(errorCode, message);
  }

  private TenantConfigurationException(ErrorCode errorCode, String message, Details details) {
    super(errorCode, message, details);
  }

  public static TenantConfigurationException missingTenantConfiguration(
      String tenant, String errorMessage) {
    return new TenantConfigurationException(
        ErrorCode.BAD_REQUEST,
        String.format(
            "Tenant configuration for '%s' does not exist. Please provide a valid tenant OR contact support to configure your tenant.",
            tenant),
        buildDetails(tenant, errorMessage));
  }

  public static TenantConfigurationException invalidJsonConfiguration(
      String tenant, String errorMessage) {
    return new TenantConfigurationException(
        ErrorCode.SERVER_ERROR,
        String.format(
            "Tenant '%s' is present, but its fields are either improperly configured or missing.",
            tenant),
        buildDetails(tenant, errorMessage));
  }

  public static TenantConfigurationException unexpectedError(String tenant, String errorMessage) {
    return new TenantConfigurationException(
        ErrorCode.SERVER_ERROR,
        String.format("Invalid Tenant: '%s'", tenant),
        buildDetails(tenant, errorMessage));
  }

  public static TenantConfigurationException missingTenantFieldConfiguration(
      String tenant, String fieldName) {
    return new TenantConfigurationException(
        ErrorCode.SERVER_ERROR,
        String.format(
            "Tenant '%s' is missing the required configuration field: '%s'.", tenant, fieldName));
  }

  private static Details buildDetails(String tenant, String errorMessage) {
    return new Details(
        TENANT_CONFIGURATION_SERVICE.getServiceName(),
        List.of(
            String.format(
                "Error fetching configuration for tenant '%s': %s", tenant, errorMessage)));
  }
}
