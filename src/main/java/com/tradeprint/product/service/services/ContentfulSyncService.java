package com.tradeprint.product.service.services;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.tradeprint.product.service.clients.retrofit.ContentfulClient;
import com.tradeprint.product.service.exceptions.RetrofitResponseCodeHandler;
import com.tradeprint.product.service.models.ContentfulAttributeEntry;
import com.tradeprint.product.service.models.ContentfulAttributeValueEntry;
import com.tradeprint.product.service.models.ContentfulLink;
import com.tradeprint.product.service.models.ContentfulProductEntry;
import com.tradeprint.product.service.models.Product;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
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

        oldProductContent = fetchEntryAsObject("q23");


      // 4. Create new entries for product, its attributes and attribute values.
      //    This method creates all child entries and links them.
//      createNewProductEntry(product, newProductEntryId);

      // 5. If product is a new version, update new entries with merchandising fields from old
      // version.
        copyMerchandisingFields(product, newProductEntryId);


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
  private String generateEntryId(String productId, String version) {
    return productId + "_" + version;
  }

  /**
   * Create new product, attribute, and attribute value entries in Contentful. This method builds
   * the JSON payloads, creates the entries, and links the child entries (attributes and their
   * attribute values) to the product.
   */
  private void createNewProductEntry(Product product, String productEntryId) throws Exception {
    // Create product entry model
    ContentfulProductEntry productEntry = new ContentfulProductEntry(product);

    // List to hold links for attribute entries.
    List<ContentfulLink> attributeLinks = new ArrayList<>();

    for (Product.Attribute attribute : product.getAttributes()) {
      if (attribute.getBuckets().contains("option")) {
        // Generate a unique ID for the attribute entry.
        String attributeEntryId = generateAttributeEntryId(product, attribute);

        // Create the Contentful attribute entry.
        ContentfulAttributeEntry attributeEntry = new ContentfulAttributeEntry(attribute);

        // Create links for attribute value entries.
        List<ContentfulLink> attributeValueLinks = new ArrayList<>();

        for (Product.AttributeValue value : attribute.getValues()) {
          String valueEntryId = UUID.randomUUID().toString();
          ContentfulAttributeValueEntry valueEntry = new ContentfulAttributeValueEntry(value);

          // Serialize the attribute value entry to JSON.
          String valueJson = objectMapper.writeValueAsString(valueEntry);
          // Create the Contentful entry for the attribute value.
          createContentfulEntry(valueEntryId, "attributeValue", valueJson);

          // Link the created attribute value.
          attributeValueLinks.add(new ContentfulLink(valueEntryId));
        }

        // Set the list of attribute value links in the attribute entry.
        attributeEntry.getFields().setAttributeValues(attributeValueLinks);

        // Serialize and create the attribute entry.
        String attributeJson = objectMapper.writeValueAsString(attributeEntry);
        createContentfulEntry(attributeEntryId, "attribute", attributeJson);

        // Link the attribute entry to the product.
        attributeLinks.add(new ContentfulLink(attributeEntryId));
      }
    }

    // Set the list of attribute links in the product entry.
    productEntry.getFields().setAttributes(attributeLinks);

    // Serialize and create the product entry.
    String productJson = objectMapper.writeValueAsString(productEntry);
    createContentfulEntry(productEntryId, "product", productJson);
  }

  // Helper method to create a Contentful entry.
  private void createContentfulEntry(String entryId, String contentType, String jsonPayload)
          throws Exception {

    RequestBody requestBody =
            RequestBody.create(MediaType.parse("application/json"), jsonPayload);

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
    retrofitResponseHandler.throwErrorIfRespnseNotOk(response, "Contentful", null);
  }

  // Helper method to generate an attribute entry ID.
  private String generateAttributeEntryId(Product product, Product.Attribute attribute) {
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
   * Copies merchandising fields from the old product entry (and its attribute and attribute value entries)
   * to the new entry using Contentful's JSON Patch format.
   */
  private void copyMerchandisingFields(Product product, String newProductEntryId) throws Exception {
    // ----- Copy merchandising fields for the product -----
    Set<String> productExclusions = new HashSet<>(
            Arrays.asList("productId", "productname", "version", "current", "status", "attributes"));
    String oldProductEntryId = generateEntryId(product.getProductId(), product.getVersion());
    ObjectNode oldProductEntry = fetchEntryAsObject(oldProductEntryId);
    if (oldProductEntry != null && oldProductEntry.has("fields")) {
      ObjectNode oldProductFields = (ObjectNode) oldProductEntry.get("fields");
      ArrayNode productPatchOps = buildPatchOperations(oldProductFields, productExclusions);

      // Retrieve current version of the new product entry
      int newProductVersion = getContentfulEntryVersion(newProductEntryId);
      patchContentfulEntry(newProductEntryId, productPatchOps, "product", newProductVersion);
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
      if (attribute.getBuckets().contains("option")) {
      String newAttributeEntryId =
              product.getProductId() + "_" + product.getVersion() + "_" + attribute.getKey();
      if (oldAttributesMap.containsKey(attribute.getKey())) {
        ObjectNode oldAttrEntry = oldAttributesMap.get(attribute.getKey());
        ObjectNode oldAttrFields = (ObjectNode) oldAttrEntry.get("fields");
        Set<String> attrExclusions = new HashSet<>(Arrays.asList("attributeName", "values"));
        ArrayNode attrPatchOps = buildPatchOperations(oldAttrFields, attrExclusions);
        patchContentfulEntry(newAttributeEntryId, attrPatchOps, "attribute", 1);

        // ----- Copy merchandising fields for each attribute value -----
        Map<String, ObjectNode> oldValuesMap = new HashMap<>();
        if (oldAttrFields.has("values")) {
          ArrayNode oldValueLinks = (ArrayNode) oldAttrFields.get("values");
          for (JsonNode valLink : oldValueLinks) {
            String oldValId = valLink.get("sys").get("id").asText();
            ObjectNode oldValEntry = fetchEntryAsObject(oldValId);
            if (oldValEntry != null && oldValEntry.has("fields")) {
              ObjectNode oldValFields = (ObjectNode) oldValEntry.get("fields");
              // Note: the field name might be "valueName" or "attributeValueName" depending on your model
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
            ArrayNode valuePatchOps = buildPatchOperations(oldValFields, valueExclusions);
            patchContentfulEntry(newValueEntryId, valuePatchOps, "attributeValue", 1);
          }
        }
      }
    }
    }
  }

  /**
   * Helper method that builds an array of JSON Patch operations from the given fields,
   * excluding any keys in {@code excludedKeys}. Each operation will replace the field value.
   */
  private ArrayNode buildPatchOperations(ObjectNode oldFields, Set<String> excludedKeys) {
    ArrayNode patchOps = objectMapper.createArrayNode();
    Iterator<String> fieldNames = oldFields.fieldNames();
    while (fieldNames.hasNext()) {
      String key = fieldNames.next();
      if (!excludedKeys.contains(key)) {
        ObjectNode op = objectMapper.createObjectNode();
        op.put("op", "replace");
        // The patch path targets the field (assumes fields are stored under the locale key already)
        op.put("path", "/fields/" + key);
        op.set("value", oldFields.get(key));
        patchOps.add(op);
      }
    }
    return patchOps;
  }



  /**
   * Retrieves the current version of a Contentful entry by fetching it from Contentful.
   */
  private int getContentfulEntryVersion(String entryId) throws Exception {
    ObjectNode entry = fetchEntryAsObject(entryId);
    if (entry != null && entry.has("sys") && entry.get("sys").has("version")) {
      return entry.get("sys").get("version").asInt();
    }
    throw new RuntimeException("Unable to retrieve version for entry: " + entryId);
  }

  /**
   * Patches an existing Contentful entry with the provided JSON Patch operations.
   * The request includes the current version of the entry via the X-Contentful-Version header.
   *
   * Assumes that your contentfulClient has a patchEntry method with the following signature:
   *   Call<ResponseBody> patchEntry(String spaceId, String environmentId, String entryId,
   *       String authHeader, String contentTypeHeader, String contentType, int version, RequestBody body);
   */
  private void patchContentfulEntry(String entryId, ArrayNode patchOps, String contentType, int version)
          throws Exception {
    RequestBody patchBody =
            RequestBody.create(MediaType.parse("application/json-patch+json"), patchOps.toString());
    Call<ResponseBody> call =
            contentfulClient.patchEntry(
                    spaceId,
                    environmentId,
                    entryId,
                    authHeader,
                    "application/json-patch+json",
                    contentType,
                    version,
                    patchBody);
    Response<ResponseBody> response = call.execute();
    if (!response.isSuccessful()) {
      throw new RuntimeException("Failed to patch entry: " + entryId);
    }
  }

  /**
   * Helper method to fetch an entry from Contentful and return it as an ObjectNode.
   * (This method remains the same as your original implementation.)
   */
  private ObjectNode fetchEntryAsObject(String entryId) throws Exception {
    Call<ResponseBody> call =
            contentfulClient.fetchEntry(spaceId, environmentId, entryId, authHeader);
    Response<ResponseBody> response = call.execute();
    if (response.isSuccessful() && response.body() != null) {
      return (ObjectNode) objectMapper.readTree(response.body().string());
    }
    return null;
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

}
