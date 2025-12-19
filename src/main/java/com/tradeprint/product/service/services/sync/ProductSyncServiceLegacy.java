package com.tradeprint.product.service.services.sync;

import com.contentful.java.cda.CDAEntry;
import com.tradeprint.product.service.enums.ProductSyncLegacyAction;
import com.tradeprint.product.service.exceptions.BusinessException;
import com.tradeprint.product.service.exceptions.ErrorCode;
import com.tradeprint.product.service.models.SyncExecution;
import com.tradeprint.product.service.models.commercetools.CommercetoolsProduct;
import com.tradeprint.product.service.models.commercetools.CommercetoolsProductVariant;
import com.tradeprint.product.service.models.commercetools.CommercetoolsSyncAvailability;
import com.tradeprint.product.service.models.contentful.ContentfulProduct;
import com.tradeprint.product.service.models.response.ProductSyncResponse;
import com.tradeprint.product.service.services.BackboneService;
import com.tradeprint.product.service.services.contentful.ContentfulService;
import com.tradeprint.product.service.utils.ContentfulTenantResolver;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@AllArgsConstructor
public class ProductSyncServiceLegacy {
  private final BackboneService backboneService;
  private final ContentfulService contentfulService;
  private final ConcurrentMap<String, SyncExecution> activeSyncs = new ConcurrentHashMap<>();

  public ProductSyncResponse sync(
      String tenant,
      String productKey,
      ProductSyncLegacyAction action,
      String variantKey,
      String environment) {
    log.info(
        "Starting sync: tenant={}, productKey={}, action={}, variantKey={}",
        tenant,
        productKey,
        action,
        variantKey);

    String syncKey = tenant + "|" + productKey;
    SyncExecution currentSync = new SyncExecution(productKey);
    SyncExecution previousSync = activeSyncs.put(syncKey, currentSync);
    if (previousSync != null) {
      log.info(
          "New sync detected for {}, cancelling previous run (id: {}), starting new run (id: {})",
          productKey,
          previousSync.getExecutionId(),
          currentSync.getExecutionId());
      previousSync.cancel();
    }

    List<String> entryIds;
    try {
      entryIds =
          switch (action) {
            case Publish -> publishProduct(
                tenant, productKey, variantKey, currentSync, environment);
            case Unpublish -> unpublishProduct(
                tenant, productKey, variantKey, currentSync, environment);
          };
    } finally {
      activeSyncs.remove(syncKey, currentSync);
      log.debug(
          "Cleaned up sync execution for {} (id: {})", productKey, currentSync.getExecutionId());
    }

    log.info(
        " Successfully completed sync: productKey={} action={} variantKey={} entryIds={} ",
        productKey,
        action,
        variantKey,
        entryIds);

    return ProductSyncResponse.builder()
        .message("Sync " + action + " Successful")
        .entryId(entryIds)
        .action(action.name())
        .build();
  }

  private List<String> publishProduct(
      String tenant,
      String productKey,
      String variantKey,
      SyncExecution syncExecution,
      String environment) {

    CommercetoolsProduct product = backboneService.getProductByKey(productKey, tenant);
    if (product.getMasterData() == null || product.getMasterData().getCurrent() == null) {
      throw new BusinessException(
          ErrorCode.UNPROCESSABLE_ENTITY, "Product has missing current Master Data");
    }

    if (!product.getMasterData().isPublished()) {
      throw new BusinessException(
          ErrorCode.UNPROCESSABLE_ENTITY, "Product is not in published state");
    }

    CommercetoolsSyncAvailability syncVersionDetails =
        backboneService.getProductVersion(productKey, tenant);

    String productVersion = "1"; // Default version

    if (syncVersionDetails != null
        && syncVersionDetails.getCurrent() != null
        && syncVersionDetails.getCurrent().getPresentVersion() != null) {
      productVersion = syncVersionDetails.getCurrent().getPresentVersion();
    }

    List<CommercetoolsProductVariant> variants =
        product.getMasterData().getCurrent().getAllVariants();

    // If a specific variantKey is provided, filter the variants list
    if (variantKey != null && !variantKey.isBlank()) {
      variants = filterVariantsBySku(variants, variantKey, productKey);
    }

    List<String> entryIds = new ArrayList<>();
    String productName = product.getMasterData().getCurrent().getName().get("en");
    if (environment != null) {
      tenant = ContentfulTenantResolver.resolveTenant(environment);
    }
    for (CommercetoolsProductVariant variant : variants) {
      checkCancelled(productKey, syncExecution);

      log.info("Processing variant: {}", variant.getSku());
      String productEntryId = productKey + "-" + variant.getSku();
      ContentfulProduct contentfulProduct = contentfulService.queryProduct(productEntryId, tenant);

      if (contentfulProduct.getProductKey() == null
          || contentfulProduct.getProductKey().isBlank()) {
        contentfulService.createProduct(
            productEntryId,
            productKey,
            productVersion,
            productName,
            variant,
            tenant,
            product.isRuleBased());
      } else {
        contentfulService.updateProduct(
            productEntryId,
            productKey,
            productVersion,
            productName,
            variant,
            tenant,
            product.isRuleBased(),
            contentfulProduct);
      }

      entryIds.add(productEntryId);
    }
    return entryIds;
  }

  private List<String> unpublishProduct(
      String tenant,
      String productKey,
      String variantKey,
      SyncExecution syncExecution,
      String environment) {
    List<String> entryIds = new ArrayList<>();

    if (environment != null) {
      tenant = ContentfulTenantResolver.resolveTenant(environment);
    }

    // Unpublish all product that match the productKey and variantKey (if provided)
    List<CDAEntry> productEntries =
        contentfulService.fetchAllMatchingProducts(tenant, productKey, variantKey);
    if (productEntries.isEmpty()) {
      String message = "No product found in Contentful with productKey='" + productKey + "'";
      if (variantKey != null) {
        message += " and variantKey='" + variantKey + "'";
      }
      throw new BusinessException(ErrorCode.NOT_FOUND, message + ".");
    }
    for (CDAEntry productEntry : productEntries) {
      checkCancelled(productKey, syncExecution);
      contentfulService.deleteProduct(productEntry.id(), tenant);
      entryIds.add(productEntry.id());
    }

    log.debug(
        "Unpublishing product in Contentful: tenant={}, productKey={}, variantKey={}",
        tenant,
        productKey,
        variantKey);
    return entryIds;
  }

  private void checkCancelled(String productKey, SyncExecution syncExecution) {
    if (syncExecution.isCancelled()) {
      log.info(
          "Sync cancelled for product '{}' (execution id: {})",
          productKey,
          syncExecution.getExecutionId());
      throw new BusinessException(
          ErrorCode.CONFLICT,
          "Sync cancelled for product '" + productKey + "' due to newer sync request.");
    }
  }

  private List<CommercetoolsProductVariant> filterVariantsBySku(
      List<CommercetoolsProductVariant> variants, String variantKey, String productKey) {

    return variants.stream()
        .filter(v -> variantKey.equals(v.getSku()))
        .findFirst()
        .map(Collections::singletonList)
        .orElseThrow(
            () ->
                new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    String.format(
                        "Variant '%s' not found for product '%s' in Commercetools",
                        variantKey, productKey)));
  }
}
