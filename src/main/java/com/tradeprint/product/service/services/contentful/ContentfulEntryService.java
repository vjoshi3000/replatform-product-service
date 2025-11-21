package com.tradeprint.product.service.services.contentful;

import com.contentful.java.cda.CDAArray;
import com.contentful.java.cda.CDAEntry;
import com.contentful.java.cma.model.CMAEntry;
import com.tradeprint.product.service.clients.ContentfulClientProvider;
import com.tradeprint.product.service.models.config.TenantConfiguration;
import com.tradeprint.product.service.services.configuration.TenantConfigurationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class ContentfulEntryService {

  private final ContentfulClientProvider clients;
  private final TenantConfigurationService tenantConfigurationService;
  private final ContentfulRetryService retryService;

  public CMAEntry fetchOne(String tenant, String entryId) {
    String description = desc("fetch", tenant, entryId, null, null, null);

    return retryService.executeWithRetry(
        () -> clients.getManagementClient(tenant).entries().fetchOne(entryId), description);
  }

  public CDAArray fetchAll(String contentType, String fieldName, String fieldValue, String tenant) {
    String description =
        desc(
            "fetch all",
            tenant,
            null,
            contentType,
            null,
            String.format("where %s='%s'", fieldName, fieldValue));

    return retryService.executeWithRetry(
        () ->
            clients
                .getDeliveryClient(tenant)
                .fetch(CDAEntry.class)
                .withContentType(contentType)
                .where("fields." + fieldName, fieldValue)
                .where("locale", "en-GB")
                .all(),
        description);
  }

  public CMAEntry create(String tenant, CMAEntry entry, String contentType) {
    String description = desc("create", tenant, entry.getId(), contentType, null, null);

    return retryService.executeWithRetry(
        () -> clients.getManagementClient(tenant).entries().create(contentType, entry),
        description,
        () -> fetchOne(tenant, entry.getId()),
        false);
  }

  public CMAEntry update(String tenant, CMAEntry entry) {
    String description = desc("update", tenant, entry.getId(), null, entry.getVersion(), null);

    return retryService.executeWithConflictResolution(
        () -> clients.getManagementClient(tenant).entries().update(entry),
        () -> fetchOne(tenant, entry.getId()),
        entry,
        description);
  }

  public CMAEntry publish(String tenant, CMAEntry entry) {
    String description = desc("publish", tenant, entry.getId(), null, entry.getVersion(), null);

    return retryService.executeWithConflictResolution(
        () -> clients.getManagementClient(tenant).entries().publish(entry),
        () -> fetchOne(tenant, entry.getId()),
        entry,
        description);
  }

  public void delete(String tenant, CMAEntry entry) {
    String description = desc("delete", tenant, entry.getId(), null, null, null);

    retryService.executeWithRetryVoid(
        () -> {
          setTenantInfo(tenant, entry);
          clients.getManagementClient(tenant).entries().delete(entry);
        },
        description,
        () -> log.info("Entry already deleted - treating as success: {}", description));
  }

  public void unpublish(String tenant, CMAEntry entry) {
    String description = desc("unpublish", tenant, entry.getId(), null, null, null);

    retryService.executeWithRetryVoid(
        () -> {
          setTenantInfo(tenant, entry);
          clients.getManagementClient(tenant).entries().unPublish(entry);
        },
        description,
        () -> log.info("Entry already unpublished - treating as success: {}", description));
  }

  private String desc(
      String operation,
      String tenant,
      String entryId,
      String contentType,
      Integer version,
      String additionalInfo) {
    StringBuilder sb = new StringBuilder(100);
    sb.append(operation);

    if (contentType != null) {
      sb.append(" ").append(contentType);
    }

    if (entryId != null) {
      sb.append(" entry[").append(entryId).append("]");
    }

    if (version != null) {
      sb.append(" v").append(version);
    }

    sb.append(" for tenant[").append(tenant).append("]");

    if (additionalInfo != null) {
      sb.append(" ").append(additionalInfo);
    }
    String description = sb.toString();
    log.info("Starting: {}", description);
    return description;
  }

  private void setTenantInfo(String tenant, CMAEntry entry) {
    TenantConfiguration config = tenantConfigurationService.getTenantConfiguration(tenant);
    entry.setSpaceId(config.getContentfulSpaceId());
    entry.setEnvironmentId(config.getContentfulEnvironment());
  }
}
