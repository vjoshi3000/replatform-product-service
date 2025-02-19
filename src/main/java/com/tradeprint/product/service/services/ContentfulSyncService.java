package com.tradeprint.product.service.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.tradeprint.product.service.ContentfulQueryBuilder;
import com.tradeprint.product.service.clients.retrofit.ContentfulClient;
import com.tradeprint.product.service.exceptions.RetrofitResponseCodeHandler;
import com.tradeprint.product.service.models.ContentfulAttributeEntry;
import com.tradeprint.product.service.models.ContentfulAttributeValueEntry;
import com.tradeprint.product.service.models.ContentfulEntry;
import com.tradeprint.product.service.models.ContentfulEntryResponse;
import com.tradeprint.product.service.models.ContentfulLink;
import com.tradeprint.product.service.models.ContentfulProductEntry;
import com.tradeprint.product.service.models.ContentfulQueryResponse;
import com.tradeprint.product.service.models.LocalizedValue;
import com.tradeprint.product.service.models.Product;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import okhttp3.MediaType;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import org.springframework.stereotype.Service;
import retrofit2.Call;
import retrofit2.Response;

@Service
@RequiredArgsConstructor
public class ContentfulSyncService {

  // Injected dependencies
  private final ProductOrchesttrationService productOrchesttrationService;
  private final ContentfulClient contentfulClient;
  private final ObjectMapper objectMapper;
  private final RetrofitResponseCodeHandler retrofitResponseHandler;

  /** Main method to sync product details to Contentful. */
  @SneakyThrows
  public String syncProduct(String productId, Integer version, String tenant) {

    Product product = productOrchesttrationService.getProduct(productId, version);
    String newProductEntryId = createNewProductEntry(product, tenant);
    String oldProductEntryId = getOldProductEntryId(product.getProductId(), tenant);
    if (oldProductEntryId != null) {
      copyMerchandisingFields(product, newProductEntryId, tenant);
    }
    return newProductEntryId;
  }

  /**
   * Create new product, attribute, and attribute value entries in Contentful. This method builds
   * the JSON payloads, creates the entries, and links the child entries (attributes and their
   * attribute values) to the product.
   */
  private String createNewProductEntry(Product product, String tenant) throws Exception {
    ContentfulProductEntry productEntry = new ContentfulProductEntry(product);

    // List to hold links for attribute entries.
    List<ContentfulLink> attributeLinks = new ArrayList<>();

    for (Product.Attribute attribute : product.getAttributes()) {
      if (attribute.getBuckets().contains("option")) {

        // Create the Contentful attribute entry.
        ContentfulAttributeEntry attributeEntry = new ContentfulAttributeEntry(attribute);

        // Create links for attribute value entries.
        List<ContentfulLink> attributeValueLinks = new ArrayList<>();

        for (Product.AttributeValue value : attribute.getValues()) {
          ContentfulAttributeValueEntry valueEntry = new ContentfulAttributeValueEntry(value);

          // Create the Contentful entry for the attribute value.
          String valueEntryId = createContentfulEntry(valueEntry, tenant);

          // Link the created attribute value.
          attributeValueLinks.add(new ContentfulLink(valueEntryId));
        }

        // Set the list of attribute value links in the attribute entry.
        attributeEntry.getFields().setAttributeValues(new LocalizedValue<>(attributeValueLinks));

        String attributeEntryId = createContentfulEntry(attributeEntry, tenant);

        // Link the attribute entry to the product.
        attributeLinks.add(new ContentfulLink(attributeEntryId));
      }
    }

    // Set the list of attribute links in the product entry.
    productEntry.getFields().setAttributes(new LocalizedValue<>(attributeLinks));

    // Serialize and create the product entry.
    return createContentfulEntry(productEntry, tenant);
  }

  // Helper method to create a Contentful entry.
  private String createContentfulEntry(ContentfulEntry entry, String tenant) throws Exception {
    Call<ContentfulEntryResponse> call =
        contentfulClient.createEntry(tenant, entry.getEntryType(), entry);

    Response<ContentfulEntryResponse> response = call.execute();
    retrofitResponseHandler.throwErrorIfRespnseNotOk(response, "Contentful", null);
    return response.body().getSys().getId();
  }

  /**
   * Copies merchandising fields for the product, its attributes, and attribute values using
   * Contentful’s JSON Patch format. Instead of iterating over the product’s attribute list, we
   * iterate over the new product entry’s attribute links.
   */
  private void copyMerchandisingFields(Product product, String newProductEntryId, String tenant)
      throws Exception {
    Set<String> productExclusions =
        new HashSet<>(Arrays.asList("productKey", "productName", "productVersion", "attributes"));
    String oldProductEntryId = getOldProductEntryId(product.getProductId(), tenant);
    ContentfulProductEntry oldProductEntry = fetchProductEntry(oldProductEntryId, tenant);

    // Update merchandising fields on the product entry
    if (oldProductEntry != null && oldProductEntry.getFields() != null) {
      ObjectNode oldProductFields = oldProductEntry.getFields().toJsonNode();
      ArrayNode productPatchOps = buildPatchOperations(oldProductFields, productExclusions);
      int newProductVersion = getContentfulEntryVersion(newProductEntryId, tenant);
      patchContentfulEntry(
          newProductEntryId,
          productPatchOps,
          oldProductEntry.getEntryType(),
          newProductVersion,
          tenant);
      publishEntry(newProductEntryId, newProductVersion + 1, tenant);
    }

    // ----- Copy merchandising fields for each attribute -----
    // Fetch the new product entry to get its attribute links (which have real, random entry IDs)
    ContentfulProductEntry newProductEntry = fetchProductEntry(newProductEntryId, tenant);
    if (newProductEntry == null
        || newProductEntry.getFields() == null
        || newProductEntry.getFields().getAttributes() == null
        || newProductEntry.getFields().getAttributes().getValue().isEmpty()) {
      return; // nothing to do if there are no attribute links
    }

    // Build a map of old attribute entries keyed by attribute name.
    Map<String, ContentfulAttributeEntry> oldAttributesMap = new HashMap<>();
    if (oldProductEntry != null
        && oldProductEntry.getFields() != null
        && oldProductEntry.getFields().getAttributes() != null) {
      for (ContentfulLink oldAttrLink : oldProductEntry.getFields().getAttributes().getValue()) {
        ContentfulAttributeEntry oldAttrEntry =
            fetchAttributeEntry(oldAttrLink.getSys().getId(), tenant);
        if (oldAttrEntry != null && oldAttrEntry.getFields() != null) {
          String attributeName = oldAttrEntry.getFields().getAttributeName().getValue();
          oldAttributesMap.put(attributeName, oldAttrEntry);
        }
      }
    }

    // Loop over the new product entry’s attribute links.
    for (ContentfulLink newAttrLink : newProductEntry.getFields().getAttributes().getValue()) {

      ContentfulAttributeEntry newAttrEntry =
          fetchAttributeEntry(newAttrLink.getSys().getId(), tenant);
      int newAttrVersion =
          (newAttrEntry != null && newAttrEntry.getSys() != null)
              ? newAttrEntry.getSys().getVersion()
              : 1;
      if (newAttrEntry != null && newAttrEntry.getFields() != null) {
        String attributeName = newAttrEntry.getFields().getAttributeName().getValue();
        if (oldAttributesMap.containsKey(attributeName)) {
          // Patch merchandising fields for the attribute.
          ContentfulAttributeEntry oldAttrEntry = oldAttributesMap.get(attributeName);
          Set<String> attrExclusions = Set.of("attributeName", "values", "attributeValues");
          ArrayNode attrPatchOps =
              buildPatchOperations(oldAttrEntry.getFields().toJsonNode(), attrExclusions);
          patchContentfulEntry(
              newAttrEntry.getSys().getId(),
              attrPatchOps,
              oldAttrEntry.getEntryType(),
              newAttrVersion,
              tenant);
          publishEntry(newAttrEntry.getSys().getId(), newAttrVersion + 1, tenant);

          // ----- Copy merchandising fields for each attribute value -----
          // Check that the new attribute entry contains value links.

          if (newAttrEntry.getFields().getAttributeValues() != null
              && !newAttrEntry.getFields().getAttributeValues().getValue().isEmpty()) {

            // Build a map of old attribute values keyed by value name.
            Map<String, ContentfulAttributeValueEntry> oldValuesMap = new HashMap<>();
            if (oldAttrEntry.getFields().getAttributeValues() != null) {
              for (ContentfulLink oldValLink :
                  oldAttrEntry.getFields().getAttributeValues().getValue()) {
                ContentfulAttributeValueEntry oldValEntry =
                    fetchAttributeValueEntry(oldValLink.getSys().getId(), tenant);
                if (oldValEntry != null && oldValEntry.getFields() != null) {
                  String valueName = oldValEntry.getFields().getAttributeValueName().getValue();
                  oldValuesMap.put(valueName, oldValEntry);
                }
              }
            }

            // Loop over new attribute value links.
            for (ContentfulLink newValLink :
                newAttrEntry.getFields().getAttributeValues().getValue()) {
              ContentfulAttributeValueEntry newValEntry =
                  fetchAttributeValueEntry(newValLink.getSys().getId(), tenant);
              int newValVersion =
                  (newValEntry != null && newValEntry.getSys() != null)
                      ? newValEntry.getSys().getVersion()
                      : 1;
              if (newValEntry != null && newValEntry.getFields() != null) {
                String newValueName = newValEntry.getFields().getAttributeValueName().getValue();
                if (oldValuesMap.containsKey(newValueName)) {
                  ContentfulAttributeValueEntry oldValEntry = oldValuesMap.get(newValueName);
                  Set<String> valueExclusions = Set.of("attributeValueName");
                  ArrayNode valuePatchOps =
                      buildPatchOperations(oldValEntry.getFields().toJsonNode(), valueExclusions);
                  patchContentfulEntry(
                      newValEntry.getSys().getId(),
                      valuePatchOps,
                      oldValEntry.getEntryType(),
                      newValVersion,
                      tenant);
                  publishEntry(newValEntry.getSys().getId(), newValVersion + 1, tenant);
                }
              }
            }
          }
        }
      }
    }
  }

  private String getOldProductEntryId(String productKey, String tenant) throws IOException {
    Map<String, Object> queryParams =
        new ContentfulQueryBuilder()
            .contentType("product")
            .filterByField("productKey", productKey)
            .orderBy("productVersion", true) // Descending order
            .limit(2)
            .build();

    Call<ContentfulQueryResponse> call = contentfulClient.queryContentful(tenant, queryParams);
    Response<ContentfulQueryResponse> response = call.execute();
    retrofitResponseHandler.throwErrorIfRespnseNotOk(response, "Contentful", null);
    // Check if there are at least 2 products, only will be newly cretaed and otehr the old one
    if (response.body().getTotal() < 2) {
      return null;
    }

    ContentfulEntryResponse entry = response.body().getItems().get(1);
    return entry.getSys().getId();
  }

  /**
   * Helper method that builds an array of JSON Patch operations from the given fields, excluding
   * any keys in {@code excludedKeys}. Each operation replaces the entire field.
   */
  private ArrayNode buildPatchOperations(ObjectNode oldFields, Set<String> excludedKeys) {
    ArrayNode patchOps = objectMapper.createArrayNode();
    Iterator<String> fieldNames = oldFields.fieldNames();
    while (fieldNames.hasNext()) {
      String key = fieldNames.next();
      if (!excludedKeys.contains(key)) {
        ObjectNode op = objectMapper.createObjectNode();
        op.put("op", "replace");
        op.put("path", "/fields/" + key);
        op.set("value", oldFields.get(key));
        patchOps.add(op);
      }
    }
    return patchOps;
  }

  /** Retrieves the current version of a Contentful entry by fetching it. */
  private int getContentfulEntryVersion(String entryId, String tenant) throws Exception {
    ObjectNode entry = fetchEntryAsObject(entryId, tenant);
    if (entry != null && entry.has("sys") && entry.get("sys").has("version")) {
      return entry.get("sys").get("version").asInt();
    }
    throw new RuntimeException("Unable to retrieve version for entry: " + entryId);
  }

  /**
   * Patches an existing Contentful entry using JSON Patch operations. The version is passed in via
   * the X-Contentful-Version header. (Assumes your contentfulClient exposes a patchEntry method.)
   */
  private void patchContentfulEntry(
      String entryId, ArrayNode patchOps, String contentType, int version, String tenant)
      throws Exception {
    RequestBody patchBody =
        RequestBody.create(MediaType.parse("application/json-patch+json"), patchOps.toString());
    Call<ResponseBody> call =
        contentfulClient.patchEntry(entryId, tenant, contentType, version, patchBody);
    Response<ResponseBody> response = call.execute();
    if (!response.isSuccessful()) {
      throw new RuntimeException("Failed to patch entry: " + entryId);
    }
  }

  /** Helper method to fetch an entry from Contentful and return it as an ObjectNode. */
  private ObjectNode fetchEntryAsObject(String entryId, String tenant) throws Exception {
    Call<ResponseBody> call = contentfulClient.fetchEntry(entryId, tenant);
    Response<ResponseBody> response = call.execute();
    if (response.isSuccessful() && response.body() != null) {
      return (ObjectNode) objectMapper.readTree(response.body().string());
    }
    return null;
  }

  // Fetches and converts a JSON entry into a ProductEntry object.
  public ContentfulProductEntry fetchProductEntry(String entryId, String tenant) throws Exception {
    ObjectNode entryNode = fetchEntryAsObject(entryId, tenant);
    if (entryNode == null) {
      return null;
    }
    ObjectMapper mapper = new ObjectMapper();
    return mapper.treeToValue(entryNode, ContentfulProductEntry.class);
  }

  // Fetches and converts a JSON entry into an AttributeEntry object.
  public ContentfulAttributeEntry fetchAttributeEntry(String entryId, String tenant)
      throws Exception {
    ObjectNode entryNode = fetchEntryAsObject(entryId, tenant);
    if (entryNode == null) {
      return null;
    }
    ObjectMapper mapper = new ObjectMapper();
    return mapper.treeToValue(entryNode, ContentfulAttributeEntry.class);
  }

  // Fetches and converts a JSON entry into an AttributeValueEntry object.
  public ContentfulAttributeValueEntry fetchAttributeValueEntry(String entryId, String tenant)
      throws Exception {
    ObjectNode entryNode = fetchEntryAsObject(entryId, tenant);
    if (entryNode == null) {
      return null;
    }
    ObjectMapper mapper = new ObjectMapper();
    return mapper.treeToValue(entryNode, ContentfulAttributeValueEntry.class);
  }

  /** Helper method to publish an entry in Contentful. */
  private void publishEntry(String entryId, Integer version, String tenant) throws Exception {
    Call<ResponseBody> call = contentfulClient.publishEntry(entryId, tenant, version);
    Response<ResponseBody> response = call.execute();
    if (!response.isSuccessful()) {
      throw new RuntimeException("Failed to publish entry: " + entryId);
    }
  }
}
