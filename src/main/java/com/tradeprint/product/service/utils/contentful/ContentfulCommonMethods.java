package com.tradeprint.product.service.utils.contentful;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.tradeprint.product.service.enums.FieldExclusions;
import com.tradeprint.product.service.models.contentful.ContentfulAttributeEntry;
import com.tradeprint.product.service.models.contentful.ContentfulAttributeValueEntry;
import com.tradeprint.product.service.models.contentful.ContentfulContentType;
import com.tradeprint.product.service.models.contentful.ContentfulEntry;
import com.tradeprint.product.service.models.contentful.ContentfulProductEntry;
import com.tradeprint.product.service.services.contentful.ContentfulService;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.SneakyThrows;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class ContentfulCommonMethods {
  private static ContentfulService contentfulService = null;

  /** Shared, thread-safe mapper reused across static patch-building helpers. */
  private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

  @Autowired
  public ContentfulCommonMethods(ContentfulService contentfulService) {
    ContentfulCommonMethods.contentfulService = contentfulService;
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
  public static void copyMerchandisingFields(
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
   * Generates JSON Patch operations for Contentful entries by: 1. Converting all fields except
   * excluded keys to 'add' operations 2. Maintaining field structure for Contentful API
   * compatibility
   *
   * @param sourceEntry Entry containing fields to copy
   * @param excludedKeys Set of field keys to exclude from patch
   * @return ArrayNode JSON Patch operations array
   */
  private static ArrayNode buildPatchOperations(
      ContentfulEntry sourceEntry, Set<String> excludedKeys) {
    ArrayNode patchOps = OBJECT_MAPPER.createArrayNode();
    sourceEntry.getFields().entrySet().stream()
        .filter(entry -> !excludedKeys.contains(entry.getKey()))
        .forEach(
            entry -> {
              ObjectNode op = OBJECT_MAPPER.createObjectNode();
              op.put("op", "add");
              op.put("path", "/fields/" + entry.getKey());
              op.set("value", OBJECT_MAPPER.valueToTree(entry.getValue()));
              patchOps.add(op);
            });
    return patchOps;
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
  public static Map<String, ContentfulAttributeEntry> mapOldAttributes(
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
   * Copies merchandising fields for attribute values by: 1. Mapping old values by their value name
   * 2. Applying patches to matching new values (excluding VALUE_EXCLUSIONS)
   *
   * @param oldAttr Source attribute entry with previous version values
   * @param newAttr Target attribute entry with new values
   * @param tenant Tenant identifier for content operations
   */
  @SneakyThrows
  private static void processAttributeValues(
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
   * Creates a lookup map of previous version's attribute values by their name.
   *
   * @param oldAttr Source attribute entry with previous values
   * @param tenant Tenant identifier for content operations
   * @return Map of value names to ContentfulAttributeValueEntry entries
   */
  @SneakyThrows
  public static Map<String, ContentfulAttributeValueEntry> mapOldValues(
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
}
