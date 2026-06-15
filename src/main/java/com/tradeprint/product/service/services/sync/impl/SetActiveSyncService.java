package com.tradeprint.product.service.services.sync.impl;

import static com.tradeprint.product.service.utils.contentful.ContentfulCommonMethods.copyMerchandisingFields;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.tradeprint.product.service.enums.ProductSyncAction;
import com.tradeprint.product.service.exceptions.BusinessException;
import com.tradeprint.product.service.exceptions.ErrorCode;
import com.tradeprint.product.service.models.PimProduct;
import com.tradeprint.product.service.models.contentful.BulkPublishRequest;
import com.tradeprint.product.service.models.contentful.ContentfulAttributeDraft;
import com.tradeprint.product.service.models.contentful.ContentfulAttributeEntry;
import com.tradeprint.product.service.models.contentful.ContentfulAttributeValueDraft;
import com.tradeprint.product.service.models.contentful.ContentfulAttributeValueEntry;
import com.tradeprint.product.service.models.contentful.ContentfulContentType;
import com.tradeprint.product.service.models.contentful.ContentfulProduct;
import com.tradeprint.product.service.models.contentful.ContentfulProductDraft;
import com.tradeprint.product.service.models.contentful.ContentfulProductEntry;
import com.tradeprint.product.service.models.contentful.LocalizedValue;
import com.tradeprint.product.service.services.ProductOrchestrationService;
import com.tradeprint.product.service.services.contentful.ContentfulService;
import com.tradeprint.product.service.services.sync.ProductSyncService;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.SneakyThrows;
import org.springframework.stereotype.Service;

@Service
public class SetActiveSyncService implements ProductSyncService {

  private final ContentfulService contentfulService;
  private final ProductOrchestrationService productOrchestrationService;
  private final ObjectMapper objectMapper;

  public SetActiveSyncService(
      ContentfulService contentfulService,
      ProductOrchestrationService productOrchestrationService,
      ObjectMapper objectMapper) {
    this.contentfulService = contentfulService;
    this.productOrchestrationService = productOrchestrationService;
    this.objectMapper = objectMapper;
  }

  @Override
  public ContentfulProductEntry sync(String productId, Integer version, String tenant) {
    PimProduct product = productOrchestrationService.getProduct(productId, version);
    if (!isProductSyncEligible(product)) {
      throw new BusinessException(
          ErrorCode.BAD_REQUEST, "Unsuccessful sync attempt: Product not eligible for CMS sync");
    }
    ContentfulProductEntry oldProductEntry =
        contentfulService.getProductByProductKey(productId, tenant);
    boolean isProductAlreadyInCms = oldProductEntry != null;
    String oldProductId = null;

    if (isProductAlreadyInCms) {
      oldProductId = oldProductEntry.getId();
    }

    ContentfulProductEntry newProductEntry =
        createProductEntry(product, tenant, isProductAlreadyInCms, oldProductId);

    if (isProductAlreadyInCms) {
      copyMerchandisingFields(newProductEntry, oldProductEntry, tenant);
    }

    return newProductEntry;
  }

  @Override
  public ProductSyncAction getAction() {
    return ProductSyncAction.SetActive;
  }

  /**
   * Creates a complete Contentful product structure including: - Product entry - Attribute entries.
   * (only for attributes with "option" bucket, excluding "Quantity") - Attribute value entries (for
   * literal values only)
   *
   * @param product Source product data from PIM
   * @param tenant Tenant identifier for content space
   * @return ContentfulProductEntry The created product entry with linked attributes
   */
  @SneakyThrows
  private ContentfulProductEntry createProductEntry(
      PimProduct product, String tenant, boolean isProductAlreadyInCms, String oldProductId) {
    List<BulkPublishRequest.Item> itemsToPublish = new ArrayList<>();

    // If an older version exists, query for it and extract the ordering.
    Map<String, List<String>> oldAttributeValuesOrder = new HashMap<>();
    List<String> oldAttributesOrder = new ArrayList<>();
    ContentfulProduct oldProduct = null;

    if (isProductAlreadyInCms) {
      oldProduct = contentfulService.queryProduct(oldProductId, tenant);
      if (oldProduct != null && oldProduct.getAttributes() != null) {
        for (ContentfulProduct.ProductAttribute oldAttr : oldProduct.getAttributes()) {
          oldAttributesOrder.add(oldAttr.getAttributeName());
          oldAttributeValuesOrder.put(oldAttr.getAttributeName(), oldAttr.getAttributeValueNames());
        }
      }
    }

    ContentfulProductDraft productDraft = new ContentfulProductDraft(product);
    List<ContentfulContentType> attributeLinks = new ArrayList<>();

    // Filter attributes to only include those with an "option" bucket (excluding "Quantity")
    List<PimProduct.Attribute> filteredAttributes =
        product.getAttributes().stream()
            .filter(
                a -> a.getBuckets().contains("option") && !"Quantity".equalsIgnoreCase(a.getKey()))
            .collect(Collectors.toList());

    // If older version exists, sort attributes based on old ordering.
    if (isProductAlreadyInCms) {
      filteredAttributes.sort(
          Comparator.comparingInt(
              a -> {
                int index = oldAttributesOrder.indexOf(a.getKey());
                return index >= 0 ? index : Integer.MAX_VALUE;
              }));
    }

    for (PimProduct.Attribute attribute : filteredAttributes) {
      ContentfulAttributeDraft attributeDraft = new ContentfulAttributeDraft(attribute);
      List<ContentfulContentType> attributeValueLinks = new ArrayList<>();

      List<PimProduct.AttributeValue> attributeValues = new ArrayList<>(attribute.getValues());
      // If an old ordering for attribute values is available, sort them accordingly.
      if (isProductAlreadyInCms) {
        List<String> oldValuesOrder = oldAttributeValuesOrder.get(attribute.getKey());
        if (oldValuesOrder != null) {
          attributeValues.sort(
              Comparator.comparingInt(
                  av -> {
                    String valueName =
                        (av instanceof PimProduct.StringLiteralValue)
                            ? ((PimProduct.StringLiteralValue) av).getStringLiteral()
                            : ((PimProduct.NumberLiteralValue) av).getNumberLiteral();
                    return oldValuesOrder.indexOf(valueName);
                  }));
        }
      }

      // Create entries for each attribute value.
      for (PimProduct.AttributeValue value : attributeValues) {
        if (value instanceof PimProduct.StringLiteralValue
            || value instanceof PimProduct.NumberLiteralValue) {
          ContentfulAttributeValueDraft valueDraft = new ContentfulAttributeValueDraft(value);
          ContentfulAttributeValueEntry valueEntry =
              (ContentfulAttributeValueEntry) contentfulService.createEntry(valueDraft, tenant);

          // Add the created entry to the bulk publish list
          itemsToPublish.add(
              new BulkPublishRequest.Item(valueEntry.getId(), valueEntry.getVersion()));

          attributeValueLinks.add(new ContentfulContentType(valueEntry.getSys().getId()));
        }
      }

      attributeDraft.getFields().setAttributeValues(new LocalizedValue<>(attributeValueLinks));
      ContentfulAttributeEntry attributeEntry =
          (ContentfulAttributeEntry) contentfulService.createEntry(attributeDraft, tenant);

      // Add the created entry to the bulk publish list
      itemsToPublish.add(
          new BulkPublishRequest.Item(attributeEntry.getId(), attributeEntry.getVersion()));

      attributeLinks.add(new ContentfulContentType(attributeEntry.getSys().getId()));
    }

    productDraft.getFields().setAttributes(new LocalizedValue<>(attributeLinks));

    ContentfulProductEntry productEntry =
        (ContentfulProductEntry)
            contentfulService.createEntryWithCustomEntryId(
                getProductEntryId(product.getProductId(), product.getVersion()),
                productDraft,
                tenant);

    itemsToPublish.add(
        new BulkPublishRequest.Item(productEntry.getId(), productEntry.getVersion()));
    contentfulService.bulkPublishEntries(itemsToPublish, tenant);

    return productEntry;
  }

  public void patchProductCurrentVersionToTrue(ContentfulProductEntry productEntry, String tenant) {
    ArrayNode productPatchOps = objectMapper.createArrayNode();
    ObjectNode patchOperation = objectMapper.createObjectNode();

    patchOperation.put("op", "add");
    patchOperation.put("path", "/fields/currentVersion/en-GB");
    patchOperation.put("value", true);

    productPatchOps.add(patchOperation);

    contentfulService.patchAndPublishContentfulEntry(productEntry, productPatchOps, tenant);
  }

  /**
   * Determines whether a product is eligible for synchronization based on its contextual status.
   *
   * <p>A product is considered eligible if it has at least one contextual status entry where:
   *
   * <ul>
   *   <li>The status is "ACTIVE" (case-insensitive, trimmed for whitespace)
   *   <li>The context is not null
   *   <li>The merchant is "Tradeprint"
   *   <li>The country is "GB"
   * </ul>
   *
   * @param product the {@link PimProduct} to evaluate for sync eligibility
   * @return {@code true} if the product meets the sync criteria, {@code false} if the product is
   *     null, has no contextual status, or doesn't match the required criteria
   */
  private boolean isProductSyncEligible(PimProduct product) {
    if (product == null || product.getContextualStatus() == null) {
      return false;
    }
    return product.getContextualStatus().stream()
        .anyMatch(
            contextualStatus ->
                "ACTIVE".equalsIgnoreCase(contextualStatus.getStatus().trim())
                    && contextualStatus.getContext() != null
                    && "Tradeprint".equals(contextualStatus.getContext().getMerchant())
                    && "GB".equals(contextualStatus.getContext().getCountry()));
  }

  private String getProductEntryId(String productKey, String version) {
    return productKey + "-" + version;
  }
}
