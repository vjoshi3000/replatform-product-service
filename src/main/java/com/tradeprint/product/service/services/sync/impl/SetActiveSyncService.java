package com.tradeprint.product.service.services.sync.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.tradeprint.product.service.enums.FieldExclusions;
import com.tradeprint.product.service.enums.ProductSyncAction;
import com.tradeprint.product.service.exceptions.BusinessException;
import com.tradeprint.product.service.exceptions.ErrorCode;
import com.tradeprint.product.service.models.PimProduct;
import com.tradeprint.product.service.models.contentful.ContentfulAttributeDraft;
import com.tradeprint.product.service.models.contentful.ContentfulAttributeEntry;
import com.tradeprint.product.service.models.contentful.ContentfulAttributeValueDraft;
import com.tradeprint.product.service.models.contentful.ContentfulAttributeValueEntry;
import com.tradeprint.product.service.models.contentful.ContentfulContentType;
import com.tradeprint.product.service.models.contentful.ContentfulEntry;
import com.tradeprint.product.service.models.contentful.ContentfulProduct;
import com.tradeprint.product.service.models.contentful.ContentfulProductDraft;
import com.tradeprint.product.service.models.contentful.ContentfulProductEntry;
import com.tradeprint.product.service.models.contentful.ContentfulProductQueryResponse;
import com.tradeprint.product.service.models.contentful.LocalizedValue;
import com.tradeprint.product.service.services.ProductOrchestrationService;
import com.tradeprint.product.service.services.contentful.ContentfulService;
import com.tradeprint.product.service.services.sync.ProductSyncService;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import lombok.SneakyThrows;

@Service
public class SetActiveSyncService implements ProductSyncService {

    private final ContentfulService contentfulService;
    private final ProductOrchestrationService productOrchestrationService;

    public SetActiveSyncService(ContentfulService contentfulService,
                                ProductOrchestrationService productOrchestrationService) {
        this.contentfulService = contentfulService;
        this.productOrchestrationService = productOrchestrationService;
    }

    @Override
    public ContentfulProductEntry sync(String productId, Integer version, String tenant) {
        PimProduct product = productOrchestrationService.getProduct(productId, version);
        if (!isProductSyncEligible(product)) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST, "Unsuccessful sync attempt: Product not eligible for CMS sync");
        }
        ContentfulProductEntry oldProductEntry = contentfulService.getProductByProductKey(productId, tenant);
        boolean isProductAlreadyInCms = oldProductEntry != null;

        ContentfulProductEntry newProductEntry = createProductEntry(product, tenant, isProductAlreadyInCms);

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
    private ContentfulProductEntry createProductEntry(PimProduct product, String tenant, boolean isProductAlreadyInCms) {
        // If an older version exists, query for it and extract the ordering.
        Map<String, List<String>> oldAttributeValuesOrder = new HashMap<>();
        List<String> oldAttributesOrder = new ArrayList<>();
        ContentfulProduct oldProduct = null;
        if (isProductAlreadyInCms) {
            oldProduct = contentfulService.queryProduct(getProductEntryId(product.getProductId(), product.getVersion()), tenant);
            if (oldProduct != null && oldProduct.getAttributes() != null) {
                for (ContentfulProduct.ProductAttribute oldAttr : oldProduct.getAttributes()) {
                    String oldAttrName = oldAttr.getAttributeName();
                    oldAttributesOrder.add(oldAttrName);
                    List<String> valueOrder = oldAttr.getAttributeValues();
                    oldAttributeValuesOrder.put(oldAttrName, valueOrder);
                }
            }
        }

        ContentfulProductDraft productDraft = new ContentfulProductDraft(product);
        List<ContentfulContentType> attributeLinks = new ArrayList<>();

        // Filter attributes to only include those with an "option" bucket (excluding "Quantity")
        List<PimProduct.Attribute> filteredAttributes = product.getAttributes()
                .stream()
                .filter(a -> a.getBuckets().contains("option") && !"Quantity".equalsIgnoreCase(a.getKey()))
                .collect(Collectors.toList());

        // If older version exists, sort attributes based on old ordering.
        if (isProductAlreadyInCms) {
            filteredAttributes.sort(Comparator.comparingInt(a -> {
                int index = oldAttributesOrder.indexOf(a.getKey());
                return index >= 0 ? index : Integer.MAX_VALUE;
            }));
        }

        // Process each attribute
        for (PimProduct.Attribute attribute : filteredAttributes) {
            ContentfulAttributeDraft attributeDraft = new ContentfulAttributeDraft(attribute);
            List<ContentfulContentType> attributeValueLinks = new ArrayList<>();

            List<PimProduct.AttributeValue> attributeValues = new ArrayList<>(attribute.getValues());
            // If an old ordering for attribute values is available, sort them accordingly.
            if (isProductAlreadyInCms) {
                List<String> oldValuesOrder = oldAttributeValuesOrder.get(attribute.getKey());
                if (oldValuesOrder != null) {
                    attributeValues.sort(Comparator.comparingInt(av -> {
                        String valueName = null;
                        if (av instanceof PimProduct.StringLiteralValue) {
                            valueName = ((PimProduct.StringLiteralValue) av).getStringLiteral();
                        } else if (av instanceof PimProduct.NumberLiteralValue) {
                            valueName = ((PimProduct.NumberLiteralValue) av).getNumberLiteral();
                        }
                        int idx = oldValuesOrder.indexOf(valueName);
                        return idx >= 0 ? idx : Integer.MAX_VALUE;
                    }));
                }
            }

            // Create entries for each attribute value.
            for (PimProduct.AttributeValue value : attributeValues) {
                if (value instanceof PimProduct.StringLiteralValue || value instanceof PimProduct.NumberLiteralValue) {
                    ContentfulAttributeValueDraft valueDraft = new ContentfulAttributeValueDraft(value);
                    ContentfulAttributeValueEntry valueEntry =
                            (ContentfulAttributeValueEntry) contentfulService.createEntry(valueDraft, tenant);
                    contentfulService.publishEntry(valueEntry.getId(), valueEntry.getVersion(), tenant);
                    attributeValueLinks.add(new ContentfulContentType(valueEntry.getSys().getId()));
                }
            }
            attributeDraft.getFields().setAttributeValues(new LocalizedValue<>(attributeValueLinks));
            ContentfulAttributeEntry attributeEntry =
                    (ContentfulAttributeEntry) contentfulService.createEntry(attributeDraft, tenant);
            contentfulService.publishEntry(attributeEntry.getId(), attributeEntry.getVersion(), tenant);
            attributeLinks.add(new ContentfulContentType(attributeEntry.getSys().getId()));
        }

        productDraft.getFields().setAttributes(new LocalizedValue<>(attributeLinks));
        return (ContentfulProductEntry) contentfulService.createEntryWithCustomEntryId(
                getProductEntryId(product.getProductId(), product.getVersion()),
                productDraft,
                tenant);
    }


    /**
     * Copies merchandising fields between product versions by: 1. Patching product-level fields
     * (excluding keys in PRODUCT_EXCLUSIONS) 2. Recursively processing attributes and their values
     *
     * @param newProduct Newly created product entry to receive merchandising data
     * @param oldProduct Previous version product entry to copy from
     * @param tenant Tenant identifier for content operations
     */
    @SneakyThrows
    private void copyMerchandisingFields(
            ContentfulProductEntry newProduct, ContentfulProductEntry oldProduct, String tenant) {
        // Patch product-level merchandising fields
        ArrayNode productPatchOps =
                buildPatchOperations(oldProduct, FieldExclusions.PRODUCT.getFields());
        contentfulService.patchAndPublishContentfulEntry(newProduct, productPatchOps, tenant);

        // Process attributes if any
        if (newProduct.getAttributes() == null) {
            return;
        }

        Map<String, ContentfulAttributeEntry> oldAttributes = mapOldAttributes(oldProduct, tenant);
        for (ContentfulContentType attrLink : newProduct.getAttributes()) {
            ContentfulAttributeEntry newAttr =
                    (ContentfulAttributeEntry)
                            contentfulService.fetchEntry(attrLink.getSys().getId(), tenant);

            ContentfulAttributeEntry oldAttr = oldAttributes.get(newAttr.getAttributeName());
            if (oldAttr != null) {
                ArrayNode attrPatchOps =
                        buildPatchOperations(oldAttr, FieldExclusions.ATTRIBUTE.getFields());
                contentfulService.patchAndPublishContentfulEntry(newAttr, attrPatchOps, tenant);
                processAttributeValues(oldAttr, newAttr, tenant);
            }
        }
    }

    /**
     * Copies merchandising fields for attribute values by: 1. Mapping old values by their value name
     * 2. Applying patches to matching new values (excluding VALUE_EXCLUSIONS)
     *
     * @param oldAttr Source attribute entry with previous version values
     * @param newAttr Target attribute entry with new values
     * @param tenant Tenant identifier for content operations
     */
    @SneakyThrows
    private void processAttributeValues(
            ContentfulAttributeEntry oldAttr, ContentfulAttributeEntry newAttr, String tenant) {
        if (newAttr.getAttributeValues() == null) {
            return;
        }

        Map<String, ContentfulAttributeValueEntry> oldValues = mapOldValues(oldAttr, tenant);
        for (ContentfulContentType valLink : newAttr.getAttributeValues()) {
            ContentfulAttributeValueEntry newVal =
                    (ContentfulAttributeValueEntry)
                            contentfulService.fetchEntry(valLink.getSys().getId(), tenant);

            ContentfulAttributeValueEntry oldVal = oldValues.get(newVal.getAttributeValueName());
            if (oldVal != null) {
                ArrayNode valuePatchOps = buildPatchOperations(oldVal, FieldExclusions.VALUE.getFields());
                contentfulService.patchAndPublishContentfulEntry(newVal, valuePatchOps, tenant);
            }
        }
    }

    /**
     * Creates a lookup map of previous version's attributes by their name s. Why this exists: -
     * Attributes may be reordered or renamed between product versions - This map ensures
     * merchandising data (e.g., descriptions, images) copies to the correct attribute by name.
     *
     * @param oldProduct Previous version product entry
     * @param tenant Tenant identifier for content operations
     * @return Map of attribute names to ContentfulAttributeEntry entries
     */
    @SneakyThrows
    private Map<String, ContentfulAttributeEntry> mapOldAttributes(
            ContentfulProductEntry oldProduct, String tenant) {
        if (oldProduct.getAttributes() == null) {
            return Collections.emptyMap();
        }

        return oldProduct.getAttributes().stream()
                .map(
                        link ->
                                (ContentfulAttributeEntry)
                                        contentfulService.fetchEntry(link.getSys().getId(), tenant))
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(ContentfulAttributeEntry::getAttributeName, attr -> attr));
    }

    /**
     * Creates a lookup map of previous version's attribute values by their name.
     *
     * @param oldAttr Source attribute entry with previous values
     * @param tenant Tenant identifier for content operations
     * @return Map of value names to ContentfulAttributeValueEntry entries
     */
    @SneakyThrows
    private Map<String, ContentfulAttributeValueEntry> mapOldValues(
            ContentfulAttributeEntry oldAttr, String tenant) {
        if (oldAttr.getAttributeValues() == null) {
            return Collections.emptyMap();
        }

        return oldAttr.getAttributeValues().stream()
                .map(
                        link ->
                                (ContentfulAttributeValueEntry)
                                        contentfulService.fetchEntry(link.getSys().getId(), tenant))
                .filter(Objects::nonNull)
                .collect(
                        Collectors.toMap(ContentfulAttributeValueEntry::getAttributeValueName, val -> val));
    }

    /**
     * Generates JSON Patch operations for Contentful entries by: 1. Converting all fields except
     * excluded keys to 'add' operations 2. Maintaining field structure for Contentful API
     * compatibility
     *
     * @param sourceEntry Entry containing fields to copy
     * @param excludedKeys Set of field keys to exclude from patch
     * @return ArrayNode JSON Patch operations array
     */
    private ArrayNode buildPatchOperations(ContentfulEntry sourceEntry, Set<String> excludedKeys) {
        ObjectMapper objectMapper = new ObjectMapper();
        ArrayNode patchOps = objectMapper.createArrayNode();
        sourceEntry.getFields().entrySet().stream()
                .filter(entry -> !excludedKeys.contains(entry.getKey()))
                .forEach(
                        entry -> {
                            ObjectNode op = objectMapper.createObjectNode();
                            op.put("op", "add");
                            op.put("path", "/fields/" + entry.getKey());
                            op.set("value", objectMapper.valueToTree(entry.getValue()));
                            patchOps.add(op);
                        });
        return patchOps;
    }

    public void patchProductCurrentVersionToTrue(ContentfulProductEntry productEntry, String tenant) {
        ObjectMapper objectMapper = new ObjectMapper();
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
