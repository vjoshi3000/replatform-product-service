package com.tradeprint.product.service.services;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.tradeprint.product.service.clients.retrofit.ContentfulClient;
import com.tradeprint.product.service.exceptions.RetrofitResponseCodeHandler;
import com.tradeprint.product.service.models.Product;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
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

  private final String spaceId = "p0pwpj6x5424";
  private final String environmentId = "dev";
  private final String authHeader = "Bearer CFPAT-HKFS8giHhXvuXWl8fIzdEXrr3EsH5PmdJkWVf07G1MU";
  // Content-Type header for Contentful Management API
  private final String contentTypeHeader = "application/vnd.contentful.management.v1+json";

  /** Main method to sync product details to Contentful. */
  public boolean syncProduct(String productId, Integer version) {
    try {
      Product product = productOrchesttrationService.getProduct(productId, version);

      // 2. Generate a new entry id for Contentful.
      // Here we simply use a composite key (productId_version). You can choose a different scheme.
      String newProductEntryId = generateEntryId(product.getProductId(), product.getVersion());

      // 3. If version > 1, then fetch the previous version content to copy merchandising fields.
      ObjectNode oldProductContent = null;
      if (product.getVersion() > 1) {
        String previousEntryId = generateEntryId(product.getProductId(), product.getVersion() - 1);
        oldProductContent = fetchEntryAsObject(previousEntryId);
      }

      // 4. Create new entries for product, its attributes and attribute values.
      //    This method creates all child entries and links them.
      createNewProductEntry(product, newProductEntryId);

      // 5. If product is a new version, update new entries with merchandising fields from old
      // version.
      if (product.getVersion() > 1 && oldProductContent != null) {
        copyMerchandisingFields(product, newProductEntryId);
      }

      // 6. Finally, publish the new product entry (and all linked entries are assumed to be
      // published either in createNewProductEntry or via separate publish calls).
      publishEntry(newProductEntryId);

    } catch (Exception ex) {
      // proper logging and error handling should be done here
      ex.printStackTrace();
      return false;
    }
    return true;
  }

  /** Generates a Contentful entry id based on product id and version. */
  private String generateEntryId(String productId, int version) {
    return productId + "_" + version;
  }

  /**
   * Create new product, attribute, and attribute value entries in Contentful. This method builds
   * the JSON payloads, creates the entries, and links the child entries (attributes and their
   * attribute values) to the product.
   */
  private void createNewProductEntry(Product product, String productEntryId) throws Exception {
    // Create product entry model
    ObjectNode productJson = createProductEntry(product);

    // Create attribute entries and link them
    ObjectNode productFields = (ObjectNode) productJson.get("fields");
    ObjectNode attributesObject = objectMapper.createObjectNode();
    ArrayNode attributesArray = attributesObject.putArray("en-GB");

    for (Product.Attribute attribute : product.getAttributes()) {
      if (attribute.getBuckets().contains("option")) {

      String attributeEntryId = generateAttributeEntryId(product,attribute);
      ObjectNode attributeJson = createAttributeEntry(attribute);

      // Create and link attribute values
      ObjectNode attributeFields = (ObjectNode) attributeJson.get("fields");
      ObjectNode valuesObject = objectMapper.createObjectNode();
      ArrayNode valuesArray = valuesObject.putArray("en-GB");

      for (Product.AttributeValue value : attribute.getValues()) {
        String valueEntryId = UUID.randomUUID().toString();
        ObjectNode valueJson = createAttributeValueEntry(value);

        // Create Contentful entry for value
        createContentfulEntry(valueEntryId, "attributeValue", valueJson);

        // Link value entry
        ObjectNode valueLink = objectMapper.createObjectNode();
        valueLink.set("sys", createLinkNode(valueEntryId));
        valuesArray.add(valueLink);
      }

      // Add values array inside "en-GB"
      attributeFields.set("attributeValues", valuesObject);

      // Create Contentful entry for attribute
      createContentfulEntry(attributeEntryId, "attribute", attributeJson);

      ObjectNode attrLink = objectMapper.createObjectNode();
      attrLink.set("sys", createLinkNode(attributeEntryId));
      attributesArray.add(attrLink);
    }
  }

    // Add attributes array inside "en-GB"
    productFields.set("attributes", attributesObject);

    // Create Contentful entry for product
    createContentfulEntry(productEntryId, "product", productJson);
  }

  // Helper method to create product JSON structure
// Helper method to create product JSON structure
  private ObjectNode createProductEntry(Product product) {
    ObjectNode productJson = objectMapper.createObjectNode();
    ObjectNode productFields = productJson.putObject("fields");

    addLocalizedField(productFields, "productId", product.getProductId());
    addLocalizedField(productFields, "productname", product.getName());
    addLocalizedField(productFields, "version", product.getVersion());
    addLocalizedField(productFields, "current", product.getCurrent());
    addLocalizedField(productFields, "status", product.getStatus());

    return productJson;
  }

  // Helper method to create attribute JSON structure
  private ObjectNode createAttributeEntry(Product.Attribute attribute) {
    ObjectNode attributeJson = objectMapper.createObjectNode();
    ObjectNode attributeFields = attributeJson.putObject("fields");

    ObjectNode attributeName = objectMapper.createObjectNode();
    attributeName.put("en-GB", attribute.getKey());
    attributeFields.set("attributeName", attributeName);

    return attributeJson;
  }

  // Helper method to create attribute value JSON structure
  private ObjectNode createAttributeValueEntry(Product.AttributeValue value) {
    ObjectNode valueJson = objectMapper.createObjectNode();
    ObjectNode valueFields = valueJson.putObject("fields");
    ObjectNode valueObject = objectMapper.createObjectNode();

    if (value instanceof Product.StringLiteralValue) {
      valueObject.put("en-GB", ((Product.StringLiteralValue) value).getStringLiteral());
    } else if (value instanceof Product.NumberLiteralValue) {
      valueObject.put("en-GB", ((Product.NumberLiteralValue) value).getNumberLiteral());
    } else if (value instanceof Product.RangeValue) {
      Product.Range range = ((Product.RangeValue) value).getRange();
      valueObject.put("en-GB", range.getMinimum() + " - " + range.getMaximum());
    }

    valueFields.set("attributeValueName", valueObject);
    return valueJson;
  }

  // Helper method to generate attribute entry ID
  private String generateAttributeEntryId(Product product,Product.Attribute attribute) {
    return product.getProductId() + "_" + product.getVersion() + "_" + UUID.randomUUID().toString();
  }

  /**
   * Helper method to create an entry in Contentful. The 'contentType' parameter is the Contentful
   * content type (e.g. "product", "attribute", or "attributeValue").
   */
  private void createContentfulEntry(String entryId, String contentType, ObjectNode payload)
      throws Exception {

    // Build the request body
    RequestBody requestBody =
        RequestBody.create(MediaType.parse("application/json"), payload.toString());

    // Call Contentful’s createEntry endpoint.
    // (Note: In many Contentful setups, you can POST to the entries endpoint without specifying an
    // ID,
    // but here we simulate using our own entryId for clarity.)
    Call<ResponseBody> call =
        contentfulClient.createEntry(
            spaceId,
            environmentId,
            entryId,
            authHeader,
            contentTypeHeader,
            contentType,
            requestBody);
    Response<ResponseBody> response = call.execute();
    retrofitResponseHandler.throwErrorIfRespnseNotOk(response, "Contetful", null);
  }


  /**
   * Copies merchandising fields from the old product version (and its attributes/values) to the
   * newly created product content.
   */
  /**
   * Updated method to copy all merchandising fields from the old version to the new entries. All
   * fields are expected to be in the localized format (under "en-GB") and the copy excludes
   * explicitly set fields.
   */
  private void copyMerchandisingFields(Product product, String newProductEntryId) throws Exception {
    // ----- Copy merchandising fields for the product -----
    Set<String> productExclusions =
        new HashSet<>(
            Arrays.asList(
                "productId", "productname", "version", "current", "status", "attributes"));
    String oldProductEntryId = generateEntryId(product.getProductId(), product.getVersion() - 1);
    ObjectNode oldProductEntry = fetchEntryAsObject(oldProductEntryId);
    if (oldProductEntry != null && oldProductEntry.has("fields")) {
      ObjectNode oldProductFields = (ObjectNode) oldProductEntry.get("fields");
      ObjectNode updateProductJson = objectMapper.createObjectNode();
      ObjectNode updateProductFields = updateProductJson.putObject("fields");
      copyFieldsFromOldToNew(oldProductFields, updateProductFields, productExclusions);
      updateContentfulEntry(newProductEntryId, updateProductJson, "product");
    }

    // ----- Copy merchandising fields for each attribute -----
    Map<String, ObjectNode> oldAttributesMap = new HashMap<>();
    if (oldProductEntry != null
        && oldProductEntry.has("fields")
        && oldProductEntry.get("fields").has("attributes")) {
      ArrayNode oldAttrLinks =
          (ArrayNode) oldProductEntry.get("fields").get("attributes").get("en-GB");
      for (JsonNode link : oldAttrLinks) {
        String oldAttrId = link.get("sys").get("id").asText();
        ObjectNode oldAttrEntry = fetchEntryAsObject(oldAttrId);
        if (oldAttrEntry != null && oldAttrEntry.has("fields")) {
          ObjectNode oldAttrFields = (ObjectNode) oldAttrEntry.get("fields");
          String attributeName = oldAttrFields.get("attributeName").get("en-GB").asText();
          oldAttributesMap.put(attributeName, oldAttrEntry);
        }
      }
    }

    // For each attribute in the new product...
    for (Product.Attribute attribute : product.getAttributes()) {
      String newAttributeEntryId =
          product.getProductId() + "_" + product.getVersion() + "_" + attribute.getKey();
      if (oldAttributesMap.containsKey(attribute.getKey())) {
        ObjectNode oldAttrEntry = oldAttributesMap.get(attribute.getKey());
        ObjectNode oldAttrFields = (ObjectNode) oldAttrEntry.get("fields");
        Set<String> attrExclusions = new HashSet<>(Arrays.asList("attributeName", "values"));
        ObjectNode updateAttrJson = objectMapper.createObjectNode();
        ObjectNode updateAttrFields = updateAttrJson.putObject("fields");
        copyFieldsFromOldToNew(oldAttrFields, updateAttrFields, attrExclusions);
        updateContentfulEntry(newAttributeEntryId, updateAttrJson, "attribute");

        // ----- Copy merchandising fields for each attribute value -----
        Map<String, ObjectNode> oldValuesMap = new HashMap<>();
        if (oldAttrFields.has("values")) {
          ArrayNode oldValueLinks = (ArrayNode) oldAttrFields.get("values");
          for (JsonNode valLink : oldValueLinks) {
            String oldValId = valLink.get("sys").get("id").asText();
            ObjectNode oldValEntry = fetchEntryAsObject(oldValId);
            if (oldValEntry != null && oldValEntry.has("fields")) {
              ObjectNode oldValFields = (ObjectNode) oldValEntry.get("fields");
              String valueName = oldValFields.get("valueName").get("en-GB").asText();
              oldValuesMap.put(valueName, oldValEntry);
            }
          }
        }

        // For each new attribute value...
        for (Product.AttributeValue newVal : attribute.getValues()) {
          String newValueEntryId = newAttributeEntryId + "_" + newVal.getType();
          String newValueName = "";
          if (newVal instanceof Product.StringLiteralValue) {
            newValueName = ((Product.StringLiteralValue) newVal).getStringLiteral();
          } else if (newVal instanceof Product.NumberLiteralValue) {
            newValueName = ((Product.NumberLiteralValue) newVal).getNumberLiteral();
          } else if (newVal instanceof Product.RangeValue) {
            Product.Range r = ((Product.RangeValue) newVal).getRange();
            newValueName = r.getMinimum() + " - " + r.getMaximum();
          }
          if (oldValuesMap.containsKey(newValueName)) {
            ObjectNode oldValEntry = oldValuesMap.get(newValueName);
            ObjectNode oldValFields = (ObjectNode) oldValEntry.get("fields");
            Set<String> valueExclusions = new HashSet<>(Collections.singletonList("valueName"));
            ObjectNode updateValJson = objectMapper.createObjectNode();
            ObjectNode updateValFields = updateValJson.putObject("fields");
            copyFieldsFromOldToNew(oldValFields, updateValFields, valueExclusions);
            updateContentfulEntry(newValueEntryId, updateValJson, "attributeValue");
          }
        }
      }
    }
  }

  /** Helper method to fetch an entry from Contentful and return it as an ObjectNode. */
  private ObjectNode fetchEntryAsObject(String entryId) throws Exception {
    Call<ResponseBody> call =
        contentfulClient.fetchEntry(spaceId, environmentId, entryId, authHeader);
    Response<ResponseBody> response = call.execute();
    if (response.isSuccessful() && response.body() != null) {
      return (ObjectNode) objectMapper.readTree(response.body().string());
    }
    return null;
  }

  /**
   * Helper method that copies fields from oldFields to newFields, skipping keys in excludedKeys.
   * Assumes that each field value is already wrapped in an "en-GB" locale.
   */
  private void copyFieldsFromOldToNew(
      ObjectNode oldFields, ObjectNode newFields, Set<String> excludedKeys) {
    Iterator<String> fieldNames = oldFields.fieldNames();
    while (fieldNames.hasNext()) {
      String key = fieldNames.next();
      if (!excludedKeys.contains(key)) {
        newFields.set(key, oldFields.get(key));
      }
    }
  }

  /** Helper method to update an existing Contentful entry. */
  private void updateContentfulEntry(String entryId, ObjectNode updatePayload, String contentType)
      throws Exception {
    RequestBody updateBody =
        RequestBody.create(MediaType.parse("application/json"), updatePayload.toString());
    Call<ResponseBody> call =
        contentfulClient.updateEntry(
            spaceId,
            environmentId,
            entryId,
            authHeader,
            contentTypeHeader,
            contentType,
            updateBody);
    Response<ResponseBody> response = call.execute();
    if (!response.isSuccessful()) {
      throw new RuntimeException("Failed to update entry: " + entryId);
    }
  }

  /** Helper method to publish an entry in Contentful. */
  private void publishEntry(String entryId) throws Exception {
    Call<ResponseBody> call =
        contentfulClient.publishEntry(spaceId, environmentId, entryId, authHeader);
    Response<ResponseBody> response = call.execute();
    if (!response.isSuccessful()) {
      throw new RuntimeException("Failed to publish entry: " + entryId);
    }
  }
  /** Helper method to create a common link node. */
  private ObjectNode createLinkNode(String entryId) {
    ObjectNode sysNode = objectMapper.createObjectNode();
    sysNode.put("type", "Link");
    sysNode.put("linkType", "Entry");
    sysNode.put("id", entryId);
    return sysNode;
  }

  /** Helper method to add a field with its value under the "en-GB" locale. */
  private void addLocalizedField(ObjectNode parent, String fieldName, Object value) {
    ObjectNode fieldNode = parent.putObject(fieldName);
    if (value instanceof String) {
      fieldNode.put("en-GB", (String) value);
    } else if (value instanceof Integer) {
      fieldNode.put("en-GB", (Integer) value);
    } else if (value instanceof Boolean) {
      fieldNode.put("en-GB", (Boolean) value);
    } else if (value instanceof Double) {
      fieldNode.put("en-GB", (Double) value);
    } else {
      fieldNode.put("en-GB", String.valueOf(value));
    }
  }
}
