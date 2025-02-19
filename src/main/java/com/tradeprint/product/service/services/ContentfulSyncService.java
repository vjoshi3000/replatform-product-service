package com.tradeprint.product.service.services;

import static com.tradeprint.product.service.constant.ServiceNames.CONTENTFUL_SERVICE;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.tradeprint.product.service.ContentfulEntryDraft;
import com.tradeprint.product.service.ContentfulQueryBuilder;
import com.tradeprint.product.service.clients.retrofit.ContentfulClient;
import com.tradeprint.product.service.exceptions.RetrofitResponseCodeHandler;
import com.tradeprint.product.service.models.AttributeEntry;
import com.tradeprint.product.service.models.AttributeValueEntry;
import com.tradeprint.product.service.models.ContentfulAttributeDraft;
import com.tradeprint.product.service.models.ContentfulAttributeValueDraft;
import com.tradeprint.product.service.models.ContentfulEntry;
import com.tradeprint.product.service.models.ContentfulLink;
import com.tradeprint.product.service.models.ContentfulProductDraft;
import com.tradeprint.product.service.models.ContentfulQueryResponse;
import com.tradeprint.product.service.models.LocalizedValue;
import com.tradeprint.product.service.models.Product;
import com.tradeprint.product.service.models.ProductEntry;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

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

  private final ProductOrchestrationService productOrchestrationService;
  private final ContentfulClient contentfulClient;
  private final ObjectMapper objectMapper;
  private final RetrofitResponseCodeHandler retrofitResponseHandler;

  // Constants for field exclusions
  private static final Set<String> PRODUCT_EXCLUSIONS = Set.of("productKey", "productName", "productVersion", "attributes");
  private static final Set<String> ATTRIBUTE_EXCLUSIONS = Set.of("attributeName", "values", "attributeValues");
  private static final Set<String> VALUE_EXCLUSIONS = Set.of("attributeValueName");

  /**
   * Synchronizes a product with Contentful by creating a new product entry and copying over merchandising
   * fields from the previous entry if one exists.
   *
   * @param productId The product ID.
   * @param version   The product version.
   * @param tenant    The tenant identifier.
   * @return The new Contentful product entry.
   */
  @SneakyThrows
  public ProductEntry syncProduct(String productId, Integer version, String tenant) {
    Product product = productOrchestrationService.getProduct(productId, version);
    ProductEntry newProductEntry = createProductEntry(product,tenant);
    ProductEntry previousProductEntry = fetchPreviousProductEntry(productId, tenant);

    if (previousProductEntry != null) {
      copyMerchandisingFields(newProductEntry, previousProductEntry, tenant);
    }

    return previousProductEntry;
  }

  /**
   * Creates a new product entry in Contentful along with its attribute and attribute value entries.
   *
   * @param product The product data.
   * @param tenant  The tenant identifier.
   * @return The new product entry.
   */
  @SneakyThrows
  private ProductEntry createProductEntry(Product product, String tenant) {
    ContentfulProductDraft productDraft = new ContentfulProductDraft(product);
    List<ContentfulLink> attributeLinks = new ArrayList<>();

    for (Product.Attribute attribute : product.getAttributes()) {
      // Only process attributes with an "option" bucket
      if (attribute.getBuckets().contains("option")) {
        ContentfulAttributeDraft attributeDraft = new ContentfulAttributeDraft(attribute);
        List<ContentfulLink> attributeValueLinks = new ArrayList<>();

        for (Product.AttributeValue value : attribute.getValues()) {
          ContentfulAttributeValueDraft valueDraft = new ContentfulAttributeValueDraft(value);
          AttributeValueEntry valueEntry = createAttributeValueContentfulEntry(valueDraft, tenant);
          attributeValueLinks.add(new ContentfulLink(valueEntry.getSys().getId()));
        }

        attributeDraft.getFields().setAttributeValues(new LocalizedValue<>(attributeValueLinks));
        AttributeEntry attributeEntry = createAttributeContentfulEntry(attributeDraft, tenant);
        attributeLinks.add(new ContentfulLink(attributeEntry.getSys().getId()));
      }
    }

    productDraft.getFields().setAttributes(new LocalizedValue<>(attributeLinks));
    return createProductContentfulEntry(productDraft, tenant);
  }

  /**
   * Creates a new ProductEntry in Contentful.
   */
  @SneakyThrows
  private ProductEntry createProductContentfulEntry(ContentfulProductDraft draft, String tenant) {
    Response<ProductEntry> response = contentfulClient
            .createProductEntry(tenant, draft.getEntryType(), draft)
            .execute();
    retrofitResponseHandler.throwErrorIfResponseNotOk(response, CONTENTFUL_SERVICE, null);
    return response.body();
  }

  /**
   * Creates a new AttributeEntry in Contentful.
   */
  @SneakyThrows
  private AttributeEntry createAttributeContentfulEntry(ContentfulAttributeDraft draft, String tenant) {
    Response<AttributeEntry> response = contentfulClient
            .createAttributeEntry(tenant, draft.getEntryType(), draft)
            .execute();
    retrofitResponseHandler.throwErrorIfResponseNotOk(response, CONTENTFUL_SERVICE, null);
    return response.body();
  }

  /**
   * Creates a new AttributeValueEntry in Contentful.
   */
  @SneakyThrows
  private AttributeValueEntry createAttributeValueContentfulEntry(ContentfulAttributeValueDraft draft, String tenant) {
    Response<AttributeValueEntry> response = contentfulClient
            .createAttributeValueEntry(tenant, draft.getEntryType(), draft)
            .execute();
    retrofitResponseHandler.throwErrorIfResponseNotOk(response, CONTENTFUL_SERVICE, null);
    return response.body();
  }


  /**
   * Copies merchandising fields from the previous product entry to the new entry.
   */
  @SneakyThrows
  private void copyMerchandisingFields(ProductEntry newProduct, ProductEntry oldProduct, String tenant) {
    // Patch product-level merchandising fields
    ArrayNode productPatchOps = buildPatchOperations(oldProduct, PRODUCT_EXCLUSIONS);
    patchAndPublishContentfulEntry(newProduct, productPatchOps, "product", tenant);

    // Process attributes if any
    if (newProduct.getAttributes() == null) return;

    Map<String, AttributeEntry> oldAttributes = mapOldAttributes(oldProduct, tenant);
    for (ContentfulLink attrLink : newProduct.getAttributes()) {
      AttributeEntry newAttr = fetchAttributeEntry(attrLink.getSys().getId(), tenant);
      if (newAttr == null) continue;

      AttributeEntry oldAttr = oldAttributes.get(newAttr.getAttributeName());
      if (oldAttr != null) {
        patchAttribute(oldAttr, newAttr, tenant);
        processAttributeValues(oldAttr, newAttr, tenant);
      }
    }
  }

  /**
   * Builds a map of old attribute entries keyed by attribute name.
   */
  @SneakyThrows
  private Map<String, AttributeEntry> mapOldAttributes(ProductEntry oldProduct, String tenant) {
    if (oldProduct.getAttributes() == null) return Collections.emptyMap();

    return oldProduct.getAttributes().stream()
            .map(link -> fetchAttributeEntry(link.getSys().getId(), tenant))
            .filter(Objects::nonNull)
            .collect(Collectors.toMap(AttributeEntry::getAttributeName, attr -> attr));
  }

  /**
   * Patches an attribute entry with merchandising fields from the old entry.
   */
  @SneakyThrows
  private void patchAttribute(AttributeEntry oldAttr, AttributeEntry newAttr, String tenant) {
    ArrayNode attrPatchOps = buildPatchOperations(oldAttr, ATTRIBUTE_EXCLUSIONS);
    patchContentfulEntry(newAttr.getSys().getId(), attrPatchOps, "attribute", newAttr.getSys().getVersion(), tenant);
    publishEntry(newAttr.getSys().getId(), newAttr.getSys().getVersion() + 1, tenant);
  }

  /**
   * Processes attribute values by copying merchandising fields from old values to new values.
   */
  @SneakyThrows
  private void processAttributeValues(AttributeEntry oldAttr, AttributeEntry newAttr, String tenant) {
    if (newAttr.getAttributeValues() == null) return;

    Map<String, AttributeValueEntry> oldValues = mapOldValues(oldAttr, tenant);
    for (ContentfulLink valLink : newAttr.getAttributeValues()) {
      AttributeValueEntry newVal = fetchAttributeValueEntry(valLink.getSys().getId(), tenant);
      if (newVal == null) continue;

      AttributeValueEntry oldVal = oldValues.get(newVal.getAttributeValueName());
      if (oldVal != null) {
        ArrayNode valuePatchOps = buildPatchOperations(oldVal, VALUE_EXCLUSIONS);
        patchContentfulEntry(newVal.getSys().getId(), valuePatchOps, "attributeValue", newVal.getSys().getVersion(), tenant);
        publishEntry(newVal.getSys().getId(), newVal.getSys().getVersion() + 1, tenant);
      }
    }
  }

  /**
   * Builds a map of old attribute values keyed by value name.
   */
  @SneakyThrows
  private Map<String, AttributeValueEntry> mapOldValues(AttributeEntry oldAttr, String tenant) {
    if (oldAttr.getAttributeValues() == null) return Collections.emptyMap();

    return oldAttr.getAttributeValues().stream()
            .map(link -> fetchAttributeValueEntry(link.getSys().getId(), tenant))
            .filter(Objects::nonNull)
            .collect(Collectors.toMap(AttributeValueEntry::getAttributeValueName, val -> val));
  }

  /**
   * Fetches the previous product entry from Contentful using the product key.
   */
  @SneakyThrows
  private ProductEntry fetchPreviousProductEntry(String productKey, String tenant) {
    Map<String, Object> queryParams = new ContentfulQueryBuilder()
            .contentType("product")
            .filterByField("productKey", productKey)
            .orderBy("productVersion", true) // Descending order
            .limit(2)
            .build();

    Call<ContentfulQueryResponse> call = contentfulClient.queryContentful(tenant, queryParams);
    Response<ContentfulQueryResponse> response = call.execute();
    retrofitResponseHandler.throwErrorIfResponseNotOk(response, "Contentful", null);

    if (response.body().getTotal() < 2) {
      return null;
    }
    // Return the previous entry (second item in the descending-ordered list)
    return response.body().getItems().get(1);
  }

  /**
   * Builds an array of JSON Patch operations from the given entry’s fields,
   * excluding the specified keys.
   */
  private ArrayNode buildPatchOperations(ContentfulEntry sourceEntry, Set<String> excludedKeys) {
    ArrayNode patchOps = objectMapper.createArrayNode();
    sourceEntry.getFields().entrySet().stream()
            .filter(entry -> !excludedKeys.contains(entry.getKey()))
            .forEach(entry -> {
              ObjectNode op = objectMapper.createObjectNode();
              op.put("op", "add");
              op.put("path", "/fields/" + entry.getKey());
              op.set("value", objectMapper.valueToTree(entry.getValue()));
              patchOps.add(op);
            });
    return patchOps;
  }

  /**
   * Patches an existing Contentful entry using JSON Patch operations.
   */
  @SneakyThrows
  private void patchContentfulEntry(String entryId, ArrayNode patchOps, String contentType, int version, String tenant) {
    RequestBody patchBody = RequestBody.create(
            MediaType.parse("application/json-patch+json"),
            patchOps.toString());
    Call<ResponseBody> call = contentfulClient.patchEntry(entryId, tenant, contentType, version, patchBody);
    Response<ResponseBody> response = call.execute();
    if (!response.isSuccessful()) {
      throw new RuntimeException("Failed to patch entry: " + entryId);
    }
  }

  /**
   * Publishes an entry in Contentful.
   */
  @SneakyThrows
  private void publishEntry(String entryId, Integer version, String tenant) {
    Call<ResponseBody> call = contentfulClient.publishEntry(entryId, tenant, version);
    Response<ResponseBody> response = call.execute();
    if (!response.isSuccessful()) {
      throw new RuntimeException("Failed to publish entry: " + entryId);
    }
  }

  /**
   * Helper method to patch and then publish an entry.
   */
  @SneakyThrows
  private void patchAndPublishContentfulEntry(ContentfulEntry entry, ArrayNode patchOps, String contentType, String tenant) {
    int currentVersion = entry.getSys().getVersion();
    patchContentfulEntry(entry.getSys().getId(), patchOps, contentType, currentVersion, tenant);
    publishEntry(entry.getSys().getId(), currentVersion + 1, tenant);
  }


  /**
   * Fetches an AttributeEntry from Contentful.
   */
  @SneakyThrows
  private AttributeEntry fetchAttributeEntry(String entryId, String tenant) {
    Response<AttributeEntry> response = contentfulClient.fetchAttributeEntry(entryId, tenant).execute();
    retrofitResponseHandler.throwErrorIfResponseNotOk(response, CONTENTFUL_SERVICE, null);
    return response.body();
  }

  /**
   * Fetches an AttributeValueEntry from Contentful.
   */
  @SneakyThrows
  private AttributeValueEntry fetchAttributeValueEntry(String entryId, String tenant) {
    Response<AttributeValueEntry> response = contentfulClient.fetchAttributeValueEntry(entryId, tenant).execute();
    retrofitResponseHandler.throwErrorIfResponseNotOk(response, CONTENTFUL_SERVICE, null);
    return response.body();
  }

  /**
   * Fetches a ProductEntry from Contentful.
   */
  @SneakyThrows
  private ProductEntry fetchProductEntry(String entryId, String tenant) {
    Response<ProductEntry> response = contentfulClient.fetchProductEntry(entryId, tenant).execute();
    retrofitResponseHandler.throwErrorIfResponseNotOk(response, CONTENTFUL_SERVICE, null);
    return response.body();
  }
}
