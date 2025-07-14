package com.tradeprint.product.service.services.sync.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.tradeprint.product.service.enums.ProductSyncAction;
import com.tradeprint.product.service.exceptions.BusinessException;
import com.tradeprint.product.service.exceptions.ErrorCode;
import com.tradeprint.product.service.models.commercetools.CommercetoolsProduct;
import com.tradeprint.product.service.models.commercetools.CommercetoolsProductCatalogData;
import com.tradeprint.product.service.models.contentful.BulkPublishRequest;
import com.tradeprint.product.service.models.contentful.ContentfulAttributeDraft;
import com.tradeprint.product.service.models.contentful.ContentfulAttributeEntry;
import com.tradeprint.product.service.models.contentful.ContentfulAttributeValueDraft;
import com.tradeprint.product.service.models.contentful.ContentfulAttributeValueEntry;
import com.tradeprint.product.service.models.contentful.ContentfulContentType;
import com.tradeprint.product.service.models.contentful.ContentfulProductDraft;
import com.tradeprint.product.service.models.contentful.ContentfulProductEntry;
import com.tradeprint.product.service.models.contentful.LocalizedValue;
import com.tradeprint.product.service.services.BackboneService;
import com.tradeprint.product.service.services.contentful.ContentfulService;
import com.tradeprint.product.service.services.sync.ProductSyncLegacyService;
import com.tradeprint.product.service.utils.contentful.ContentfulCommonMethods;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@AllArgsConstructor
public class CommercetoolsPublishSyncService implements ProductSyncLegacyService {
  private final BackboneService backboneService;
  private final ContentfulService contentfulService;
  private final ObjectMapper objectMapper;

  @Override
  public List<ContentfulProductEntry> sync(String productKey, String tenant) {
    CommercetoolsProduct commercetoolsProduct = backboneService.getProductByKey(productKey, tenant);

    if (commercetoolsProduct == null) {
      throw new BusinessException(
          ErrorCode.BAD_REQUEST, "Unsuccessful sync attempt: Product not found in backbone.");
    }

    List<ContentfulProductEntry> productEntries = new ArrayList<>();

    // 1. Get all the product variants
    List<CommercetoolsProductCatalogData.ProductData.ProductVariant> variants =
        commercetoolsProduct.getMasterData().getCurrent().getAllVariants();

    log.info("Total variants: {}", variants.size());

    // 2. Loop through the product variants and process each of them separately
    for (CommercetoolsProductCatalogData.ProductData.ProductVariant variant : variants) {
      log.info("Processing variant: {}", variant.getSku());
      ContentfulProductEntry oldProductEntry =
          contentfulService.getProductByVariantKey(variant.getSku(), tenant);
      boolean isProductAlreadyInCms = oldProductEntry != null;

      // 2.1 If product already exists in contentful then just update it
      if (isProductAlreadyInCms) {
        ContentfulProductEntry updatedProduct =
            updateExistingEntry(oldProductEntry, commercetoolsProduct, variant, tenant);
        productEntries.add(updatedProduct);

      } else {
        ContentfulProductEntry newProductEntry =
            createProductEntry(commercetoolsProduct, variant, tenant);
        productEntries.add(newProductEntry);
      }
    }

    return productEntries;
  }

  /**
   * Creates a new Contentful product entry based on Commercetools product data.
   *
   * @param commercetoolsProduct The Commercetools product containing master data and metadata
   * @param variant The specific product variant to create in Contentful
   * @param tenant The tenant identifier for space/environment configuration
   * @return The created Contentful product entry after publishing
   */
  private ContentfulProductEntry createProductEntry(
      CommercetoolsProduct commercetoolsProduct,
      CommercetoolsProductCatalogData.ProductData.ProductVariant variant,
      String tenant) {

    // List to store all entries that need to be bulk published at the end
    // Required because Contentful creates draft entries by default
    List<BulkPublishRequest.Item> itemsToPublish = new ArrayList<>();

    // Initialize fields builder for the product draft
    // Attributes will be added later before building the final draft
    ContentfulProductDraft.Fields.FieldsBuilder contentfulProductFieldsBuilder =
        ContentfulProductDraft.Fields.builder()
            .productKey(new LocalizedValue<>(commercetoolsProduct.getKey()))
            .productName(
                new LocalizedValue<>(
                    commercetoolsProduct.getMasterData().getCurrent().getName().get("en")))
            .productVersion(
                new LocalizedValue<>(
                    backboneService.getProductVersion(commercetoolsProduct.getKey(), tenant)))
            .variantKey(new LocalizedValue<>(variant.getSku()))
            .variantId(new LocalizedValue<>(variant.getId().toString()));

    // List to store references to all attribute entries that will be linked to this product
    List<ContentfulContentType> attributeLinks = new ArrayList<>();

    // Get all attributes from the product variant
    List<CommercetoolsProductCatalogData.ProductData.ProductVariant.Attribute> attributes =
        variant.getAttributes();

    log.info("Total attributes: {}", attributes.size());

    // Process each attribute to create corresponding Contentful entries
    for (CommercetoolsProductCatalogData.ProductData.ProductVariant.Attribute attribute :
        attributes) {

      if (isValidForSync(attribute, Boolean.parseBoolean(commercetoolsProduct.getRuleBased()))) {
        createNewAttribute(attribute, itemsToPublish, attributeLinks, tenant);
      }
    }

    // Add all attribute references to the product fields
    contentfulProductFieldsBuilder.attributes(new LocalizedValue<>(attributeLinks));
    ContentfulProductDraft contentfulProductDraft =
        ContentfulProductDraft.builder().fields(contentfulProductFieldsBuilder.build()).build();

    // Create the product entry in Contentful with a custom ID
    ContentfulProductEntry productEntry =
        (ContentfulProductEntry)
            contentfulService.createEntryWithCustomEntryId(
                getProductEntryId(commercetoolsProduct.getKey(), variant.getSku()),
                contentfulProductDraft,
                tenant);

    // Add the product entry to be published along with its attributes
    itemsToPublish.add(
        new BulkPublishRequest.Item(productEntry.getId(), productEntry.getVersion()));

    // Publish all created entries (product and attributes) in a single bulk operation
    contentfulService.bulkPublishEntries(itemsToPublish, tenant);

    return productEntry;
  }

  /**
   * Updates an existing Contentful product entry with changes from Commercetools.
   *
   * @param existingProduct The existing Contentful product entry to update
   * @param commercetoolsProduct The source Commercetools product with updated data
   * @param variant The specific variant being synchronized
   * @param tenant The tenant identifier for space/environment configuration
   * @return The updated Contentful product entry
   */
  private ContentfulProductEntry updateExistingEntry(
      ContentfulProductEntry existingProduct,
      CommercetoolsProduct commercetoolsProduct,
      CommercetoolsProductCatalogData.ProductData.ProductVariant variant,
      String tenant) {

    // 1. Prepare list of changes to batch publish at the end
    List<BulkPublishRequest.Item> itemsToPublish = new ArrayList<>();

    // This will be used to store all the attribute links of the newly created attributes
    List<ContentfulContentType> attributeLinks = new ArrayList<>();

    // 2. Check for product-level updates (name, version etc.)
    ArrayNode productPatchOps =
        checkProductLevelUpdates(existingProduct, commercetoolsProduct, variant, tenant);

    if (!productPatchOps.isEmpty()) {
      contentfulService.patchAndPublishContentfulEntry(existingProduct, productPatchOps, tenant);
    }

    // 3. Fetch existing attributes from Contentful
    Map<String, ContentfulAttributeEntry> attributeEntryMap =
        ContentfulCommonMethods.mapOldAttributes(existingProduct, tenant);

    // 4. Get the current attributes from the commercetools product
    List<CommercetoolsProductCatalogData.ProductData.ProductVariant.Attribute> attributes =
        variant.getAttributes();

    // Track which attributes we've processed to identify deletions later
    Set<String> processedAttributeNames = new HashSet<>();

    // 5. Process each attribute from commercetools
    for (CommercetoolsProductCatalogData.ProductData.ProductVariant.Attribute attribute :
        attributes) {
      // Extract English name from attribute label
      Object attributeLabelObj = attribute.getLabel();
      Map<?, ?> labelMap = (Map<?, ?>) attributeLabelObj;
      String attributeName = (String) labelMap.get("en");
      if (attributeName == null) continue;

      processedAttributeNames.add(attributeName);

      if (attributeEntryMap.get(attributeName) != null) {

        // Attribute exists in both systems - update it
        ContentfulAttributeEntry existingAttributeEntry = attributeEntryMap.get(attributeName);

        updateExistingAttribute(existingAttributeEntry, attribute, tenant);

      } else {
        // Attribute exists in commercetools but not in Contentful - create it
        if (isValidForSync(attribute, Boolean.parseBoolean(commercetoolsProduct.getRuleBased()))) {
          ContentfulAttributeEntry newAttributeEntry =
              createNewAttribute(attribute, itemsToPublish, attributeLinks, tenant);
          attributeEntryMap.put(attributeName, newAttributeEntry);
        }
      }
    }

    // 6. Find attributes that exist in Contentful but not in commercetools (to be deleted)
    List<ContentfulAttributeEntry> attributesToDelete = new ArrayList<>();
    for (Map.Entry<String, ContentfulAttributeEntry> entry : attributeEntryMap.entrySet()) {
      if (!processedAttributeNames.contains(entry.getKey())) {
        attributesToDelete.add(entry.getValue());
      }
    }

    // 7. Delete orphaned attributes (removed from commercetools)
    if (!attributesToDelete.isEmpty()) {
      for (ContentfulAttributeEntry contentfulAttributeEntry : attributesToDelete) {
        try {
          contentfulService.unpublishAndDeleteEntryByEntryId(
              contentfulAttributeEntry.getId(), contentfulAttributeEntry.getVersion(), tenant);
        } catch (Exception e) {
          log.error(
              "Failed to delete attribute with ID {}: {}",
              contentfulAttributeEntry.getId(),
              e.getMessage());
        }
      }
    }

    // 8. Update product's attribute references if needed
    if (!attributesToDelete.isEmpty() || !itemsToPublish.isEmpty()) {
      List<ContentfulContentType> updatedAttributeLinks = new ArrayList<>();

      // Rebuild attribute references list
      for (String attributeName : processedAttributeNames) {
        ContentfulAttributeEntry entry = attributeEntryMap.get(attributeName);
        if (entry != null) {
          updatedAttributeLinks.add(new ContentfulContentType(entry.getSys().getId()));
        }
      }

      // Prepare patch operation for attribute references
      ArrayNode attributePatchOps = objectMapper.createArrayNode();
      ObjectNode op = objectMapper.createObjectNode();
      op.put("op", "replace");
      op.put("path", "/fields/attributes/en-GB");
      op.set("value", objectMapper.valueToTree(updatedAttributeLinks));
      attributePatchOps.add(op);

      contentfulService.patchAndPublishContentfulEntry(existingProduct, attributePatchOps, tenant);
    }

    // 9. Bulk publish all new entries if any
    if (!itemsToPublish.isEmpty()) {
      contentfulService.bulkPublishEntries(itemsToPublish, tenant);
    }

    return existingProduct;
  }

  /**
   * Updates an existing Contentful attribute entry with new values from Commercetools. Handles
   * synchronization of attribute values between Commercetools and Contentful by: - Adding new
   * values that exist in Commercetools but not in Contentful - Deleting values that exist in
   * Contentful but not in Commercetools - Updating references to maintain consistency
   *
   * @param existingAttributeEntry The existing Contentful attribute entry to update
   * @param attribute The Commercetools attribute containing updated values
   * @param tenant The tenant identifier for space/environment configuration
   */
  private void updateExistingAttribute(
      ContentfulAttributeEntry existingAttributeEntry,
      CommercetoolsProductCatalogData.ProductData.ProductVariant.Attribute attribute,
      String tenant) {

    // 1. Get existing attribute values from Contentful
    Map<String, ContentfulAttributeValueEntry> attributeValueEntryMap =
        ContentfulCommonMethods.mapOldValues(existingAttributeEntry, tenant);

    // 2. Process attribute values from Commercetools
    Map<String, Object> commercetoolsValueMap = new HashMap<>();
    LinkedList<?> valuesList = convertAttributeValues(attribute.getValue());

    // Extract English values from Commercetools attribute values
    for (Object value : valuesList) {
      if (value instanceof Map<?, ?> valueMap) {
        Object labelObj = valueMap.get("label");
        if (labelObj instanceof Map<?, ?> labelMap) {
          String enValue = (String) labelMap.get("en");
          // Store with English label as key for comparison
          commercetoolsValueMap.put(enValue, value);
        }
      }
    }

    // 3. Prepare list of value links to keep (existing values that match Commercetools)
    List<ContentfulContentType> updatedLinks =
        attributeValueEntryMap.entrySet().stream()
            .filter(entry -> commercetoolsValueMap.containsKey(entry.getKey())) // Check by label
            .map(entry -> new ContentfulContentType(entry.getValue().getSys().getId()))
            .collect(Collectors.toList());

    // 4. Add new values that exist in Commercetools but not in Contentful
    List<BulkPublishRequest.Item> newEntries = new ArrayList<>();

    commercetoolsValueMap.forEach(
        (enValue, valueObj) -> {
          if (!attributeValueEntryMap.containsKey(enValue)) {
            // Create new attribute value entry
            ContentfulAttributeValueEntry newEntry = createAttributeValueEntry(enValue, tenant);

            // Track for bulk publishing
            newEntries.add(new BulkPublishRequest.Item(newEntry.getId(), newEntry.getVersion()));

            // Add to reference list
            updatedLinks.add(new ContentfulContentType(newEntry.getSys().getId()));
          }
        });

    // 5. Identify values to delete (exist in Contentful but not Commercetools)
    List<ContentfulAttributeValueEntry> entriesToDelete =
        attributeValueEntryMap.entrySet().stream()
            .filter(
                entry ->
                    valuesList.stream()
                        .noneMatch(
                            value -> {
                              // Match by 'key' field if value is a Map
                              if (value instanceof Map<?, ?> valueMap) {
                                return entry.getKey().equals(valueMap.get("key"));
                              }
                              // Direct comparison otherwise
                              return entry.getKey().equals(value);
                            }))
            .map(Map.Entry::getValue)
            .toList();

    // Delete orphaned entries and track successful deletions
    List<String> deletedEntryIds = new ArrayList<>();
    for (ContentfulAttributeValueEntry deletionInfo : entriesToDelete) {
      try {
        contentfulService.unpublishAndDeleteEntryByEntryId(
            deletionInfo.getId(), deletionInfo.getVersion(), tenant);
        deletedEntryIds.add(deletionInfo.getId());
      } catch (Exception e) {
        log.error("Failed to delete Contentful entry {}", deletionInfo.getId(), e);
      }
    }

    // 6. Update references if there were changes
    if (!newEntries.isEmpty() || !deletedEntryIds.isEmpty()) {
      // First publish new entries if any
      if (!newEntries.isEmpty()) {
        contentfulService.bulkPublishEntries(newEntries, tenant);
      }

      // Prepare JSON Patch operation to update references
      ArrayNode patchOps = objectMapper.createArrayNode();
      ObjectNode op = objectMapper.createObjectNode();
      op.put("op", "replace");
      op.put("path", "/fields/attributeValues/en-GB");
      op.set("value", objectMapper.valueToTree(updatedLinks));
      patchOps.add(op);

      // Apply the update to the attribute entry
      contentfulService.patchAndPublishContentfulEntry(existingAttributeEntry, patchOps, tenant);
    }
  }

  /**
   * Creates a new Contentful attribute value entry with the specified value.
   *
   * @param value The attribute value to create (English version)
   * @param tenant The tenant identifier for space/environment configuration
   * @return The newly created Contentful attribute value entry
   */
  private ContentfulAttributeValueEntry createAttributeValueEntry(String value, String tenant) {

    // Build the draft entry with the provided value
    ContentfulAttributeValueDraft draft =
        ContentfulAttributeValueDraft.builder()
            .fields(
                ContentfulAttributeValueDraft.Fields.builder()
                    .attributeValueName(new LocalizedValue<>(value))
                    .build())
            .build();

    // Create the entry in Contentful and return the created entity
    return (ContentfulAttributeValueEntry) contentfulService.createEntry(draft, tenant);
  }

  /**
   * Compares product-level fields between Contentful and Commercetools and generates JSON Patch
   * operations for any differences found.
   *
   * @param existingProduct The current Contentful product entry to check against
   * @param commercetoolsProduct The source Commercetools product with potential updates
   * @return ArrayNode containing JSON Patch operations for required updates (empty if no changes
   *     needed)
   */
  private ArrayNode checkProductLevelUpdates(
      ContentfulProductEntry existingProduct,
      CommercetoolsProduct commercetoolsProduct,
      CommercetoolsProductCatalogData.ProductData.ProductVariant variant,
      String tenant) {

    // Initialize array to hold all patch operations
    ArrayNode patchOps = objectMapper.createArrayNode();

    // Get current field values from Contentful entry
    Map<String, Object> existingFields = existingProduct.getFields();

    // 1. Check for product name changes
    String newName = commercetoolsProduct.getMasterData().getCurrent().getName().get("en");
    Map<?, ?> existingNameValue = (Map<?, ?>) existingFields.get("productName");
    if (existingNameValue != null) {
      String existingName = (String) existingNameValue.get("en-GB");
      if (!existingName.equals(newName)) {
        // Create patch operation for name update
        ObjectNode op = objectMapper.createObjectNode();
        op.put("op", "replace"); // Operation type
        op.put("path", "/fields/productName/en-GB"); // Field path to update
        op.put("value", newName); // New value
        patchOps.add(op); // Add to operations list
      }
    }

    // 2. Check for version changes
    String newVersion =
        backboneService.getProductVersion(
            commercetoolsProduct.getKey(), tenant); // Adjust based on actual type
    Map<?, ?> existingVersionValue = (Map<?, ?>) existingFields.get("productVersion");
    if (existingVersionValue != null) {
      String existingVersion = (String) existingVersionValue.get("en-GB");
      if (!newVersion.equals(existingVersion)) {
        // Create patch operation for version update
        ObjectNode versionOp = objectMapper.createObjectNode();
        versionOp.put("op", "replace"); // Operation type
        versionOp.put("path", "/fields/productVersion/en-GB"); // Field path to update
        versionOp.put("value", newVersion); // New value
        patchOps.add(versionOp); // Add to operations list
      }
    }

    // 3. Check for variantId changes
    String newVariantId = String.valueOf(variant.getId());
    Map<?, ?> existingVariantIdValue = (Map<?, ?>) existingFields.get("variantId");
    if (existingVariantIdValue != null) {
      String existingVariantId = (String) existingVariantIdValue.get("en-GB");
      if (!newVariantId.equals(existingVariantId)) {
        ObjectNode variantOp = objectMapper.createObjectNode();
        variantOp.put("op", "replace");
        variantOp.put("path", "/fields/variantId/en-GB");
        variantOp.put("value", newVariantId);
        patchOps.add(variantOp);
      }
    }
    return patchOps; // Return all collected patch operations
  }

  /**
   * Creates a new Contentful attribute entry with its associated values.
   *
   * @param attribute The Commercetools attribute containing name and values
   * @param itemsToPublish List to collect entries that need bulk publishing
   * @param attributeLinks List to store references to created attribute entries
   * @param tenant The tenant identifier for space/environment configuration
   * @return The created Contentful attribute entry
   */
  private ContentfulAttributeEntry createNewAttribute(
      CommercetoolsProductCatalogData.ProductData.ProductVariant.Attribute attribute,
      List<BulkPublishRequest.Item> itemsToPublish,
      List<ContentfulContentType> attributeLinks,
      String tenant) {
    // Extract English name from the attribute label
    Object attributeLabelObj = attribute.getLabel();
    Map<?, ?> attributeLabelMap = (Map<?, ?>) attributeLabelObj;
    String attributeName = (String) attributeLabelMap.get("en");

    // Initialize builder for attribute fields with the extracted name
    ContentfulAttributeDraft.Fields.FieldsBuilder attributeFieldsBuilder =
        ContentfulAttributeDraft.Fields.builder()
            .attributeName(new LocalizedValue<>(attributeName));

    // List to store references to all attribute value entries
    List<ContentfulContentType> attributeValueLinks = new ArrayList<>();

    // Convert attribute values to a consistent format
    Object attributeValues = attribute.getValue();
    LinkedList<?> valuesList = convertAttributeValues(attributeValues);

    // Process each attribute value to create corresponding Contentful entries
    for (Object value : valuesList) {
      // 1. Check if value is in Map format (JSON structure)
      if (value instanceof Map<?, ?> valueMap) {

        // 2. Extract the label object which contains translations
        Object labelObj = valueMap.get("label");

        // 3. Verify label is a Map containing language codes
        if (labelObj instanceof Map<?, ?> labelMap) {

          // 4. Get the English translation of the value
          Object enValue = labelMap.get("en");

          // 5. If English value exists, create attribute value entry
          if (enValue != null) {

            // Create the attribute value entry in Contentful
            ContentfulAttributeValueEntry valueEntry =
                createAttributeValueEntry(enValue.toString(), tenant);

            // Add to bulk publish list and store reference
            itemsToPublish.add(
                new BulkPublishRequest.Item(valueEntry.getId(), valueEntry.getVersion()));

            attributeValueLinks.add(new ContentfulContentType(valueEntry.getSys().getId()));
          }
        }
      }
    }

    // Add all value references to the attribute fields
    attributeFieldsBuilder.attributeValues(new LocalizedValue<>(attributeValueLinks));

    // Build complete attribute draft
    ContentfulAttributeDraft contentfulAttributeDraft =
        ContentfulAttributeDraft.builder().fields(attributeFieldsBuilder.build()).build();

    // Create the main attribute entry in Contentful
    ContentfulAttributeEntry attributeEntry =
        (ContentfulAttributeEntry) contentfulService.createEntry(contentfulAttributeDraft, tenant);

    // Add to bulk publish list and store reference
    itemsToPublish.add(
        new BulkPublishRequest.Item(attributeEntry.getId(), attributeEntry.getVersion()));

    attributeLinks.add(new ContentfulContentType(attributeEntry.getSys().getId()));

    return attributeEntry;
  }

  private boolean isValidForSync(
      CommercetoolsProductCatalogData.ProductData.ProductVariant.Attribute attribute,
      boolean isRuleBased) {

    if (isRuleBased) {
      return attribute.getSelectable() != null && Boolean.parseBoolean(attribute.getSelectable());
    } else {
      final Object value = attribute.getValue();

      if (value instanceof List) {
        // This replaces the original valueInValue.getValue().size() check
        return ((List<?>) value).size() > 1;
      } else if (value instanceof Map) {
        // Handle map/dictionary cases
        return !((Map<?, ?>) value).isEmpty();
      } else {
        // Single values are considered valid
        return true;
      }
    }
  }

  private String getProductEntryId(String productKey, String variantKey) {
    return productKey + "-" + variantKey;
  }

  private LinkedList<?> convertAttributeValues(Object attributeValues) {
    if (attributeValues instanceof ArrayList) {
      // If it's an ArrayList, create a new LinkedList with the same contents
      return new LinkedList<>((ArrayList<?>) attributeValues);
    } else if (attributeValues instanceof LinkedHashMap) {
      // If it's a LinkedHashMap, return empty LinkedList
      return new LinkedList<>();
    }
    // For any other type, return empty LinkedList as well
    return new LinkedList<>();
  }

  @Override
  public ProductSyncAction getAction() {
    return ProductSyncAction.Publish;
  }
}
