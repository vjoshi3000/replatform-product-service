package com.tradeprint.product.service.services.sync.impl;

import static com.tradeprint.product.service.utils.contentful.ContentfulCommonMethods.copyMerchandisingFields;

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
import com.tradeprint.product.service.models.contentful.ContentfulProduct;
import com.tradeprint.product.service.models.contentful.ContentfulProductDraft;
import com.tradeprint.product.service.models.contentful.ContentfulProductEntry;
import com.tradeprint.product.service.models.contentful.LocalizedValue;
import com.tradeprint.product.service.services.BackboneService;
import com.tradeprint.product.service.services.contentful.ContentfulService;
import com.tradeprint.product.service.services.sync.ProductSyncService;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@AllArgsConstructor
public class CommercetoolsPublishSyncService implements ProductSyncService {
  private final BackboneService backboneService;
  private final ContentfulService contentfulService;

  @Override
  public ContentfulProductEntry sync(String productKey, Integer version, String tenant) {
    CommercetoolsProduct commercetoolsProduct = backboneService.getProductByKey(productKey, tenant);

    if (commercetoolsProduct == null) {
      throw new BusinessException(
          ErrorCode.BAD_REQUEST, "Unsuccessful sync attempt: Product not eligible for CMS sync");
    }

    List<ContentfulProductEntry> productEntries = new ArrayList<>();

    List<CommercetoolsProductCatalogData.ProductData.ProductVariant> variants =
        commercetoolsProduct.getMasterData().getCurrent().getAllVariants();

    log.info("Total variants: {}", variants.size());

    for (CommercetoolsProductCatalogData.ProductData.ProductVariant variant : variants) {
      log.info("Processing variant: {}", variant.getSku());
      ContentfulProductEntry oldProductEntry =
          contentfulService.getProductByVariantKey(variant.getSku(), tenant);
      boolean isProductAlreadyInCms = oldProductEntry != null;

      String oldProductId = null;

      if (isProductAlreadyInCms) {
        oldProductId = oldProductEntry.getId();
      }

      ContentfulProductEntry newProductEntry =
          createProductEntry(
              commercetoolsProduct, variant, tenant, isProductAlreadyInCms, oldProductId);

      if (isProductAlreadyInCms) {
        copyMerchandisingFields(newProductEntry, oldProductEntry, tenant);
      }

      productEntries.add(newProductEntry);
    }

    return productEntries.get(0);
  }

  private ContentfulProductEntry createProductEntry(
      CommercetoolsProduct commercetoolsProduct,
      CommercetoolsProductCatalogData.ProductData.ProductVariant variant,
      String tenant,
      Boolean isProductAlreadyInCms,
      String oldProductId) {
    List<BulkPublishRequest.Item> itemsToPublish = new ArrayList<>();

    // if an older version exists, query for it and extract the ordering

    Map<String, List<String>> oldAttributeValuesOrder = new HashMap<>();
    List<String> oldAttributesOrder = new ArrayList<>();
    ContentfulProduct oldProduct = null;
    if (isProductAlreadyInCms) {
      oldProduct = contentfulService.queryProduct(oldProductId, tenant);
      if (oldProduct != null && oldProduct.getAttributes() != null) {
        for (ContentfulProduct.ProductAttribute oldAttr : oldProduct.getAttributes()) {
          oldAttributesOrder.add(oldAttr.getAttributeName());
          oldAttributeValuesOrder.put(oldAttr.getAttributeName(), oldAttr.getAttributeValues());
        }
      }
    }

    ContentfulProductDraft.Fields.FieldsBuilder contentfulProductFieldsBuilder =
        ContentfulProductDraft.Fields.builder()
            .productKey(new LocalizedValue<>(commercetoolsProduct.getKey()))
            .productName(
                new LocalizedValue<>(
                    commercetoolsProduct.getMasterData().getCurrent().getName().get("en")))
            .productVersion(new LocalizedValue<>(commercetoolsProduct.getVersion().toString()))
            .variantKey(new LocalizedValue<>(variant.getSku()));
    List<ContentfulContentType> attributeLinks = new ArrayList<>();

    List<CommercetoolsProductCatalogData.ProductData.ProductVariant.Attribute> attributes =
        variant.getAttributes();

    // If older version exists, sort attributes based on old ordering.
    if (isProductAlreadyInCms) {
      attributes.sort(
          Comparator.comparingInt(
              a -> {
                int index = oldAttributesOrder.indexOf(a.getName());
                return index >= 0 ? index : Integer.MAX_VALUE;
              }));
    }

    log.info("Total attributes: {}", attributes.size());
    for (CommercetoolsProductCatalogData.ProductData.ProductVariant.Attribute attribute :
        attributes) {

      if (isValidForSync(attribute, Boolean.parseBoolean(commercetoolsProduct.getRuleBased()))) {
        ContentfulAttributeDraft.Fields.FieldsBuilder attributeFieldsBuilder =
            ContentfulAttributeDraft.Fields.builder()
                .attributeName(new LocalizedValue<>(attribute.getName()));
        List<ContentfulContentType> attributeValueLinks = new ArrayList<>();

        Object attributeValues = attribute.getValue();
        LinkedList<?> valuesList = convertAttributeValues(attributeValues);

        // If an old ordering for attribute values is available, sort them accordingly.
        if (isProductAlreadyInCms) {
          List<String> oldValuesOrder = oldAttributeValuesOrder.get(attribute.getName());
          if (oldValuesOrder != null) {
            valuesList.sort(
                Comparator.comparingInt(
                    av -> {
                      // 1. Cast to Map since each value is an object
                      if (av instanceof Map) {
                        Map<?, ?> valueMap = (Map<?, ?>) av;

                        // 2. Get the label object
                        Object labelObj = valueMap.get("label");

                        // 3. Get the English value
                        if (labelObj instanceof Map) {
                          Map<?, ?> labelMap = (Map<?, ?>) labelObj;
                          String enValue = (String) labelMap.get("en");

                          // 4. Find its position in the old order
                          return oldValuesOrder.indexOf(enValue);
                        }
                      }
                      // If structure is invalid, push to end
                      return Integer.MAX_VALUE;
                    }));
          }
        }

        // create entry for each of the attribute values
        for (Object value : valuesList) {
          // 1. First check if the value is a Map (like your JSON structure)
          if (value instanceof Map) {
            Map<?, ?> valueMap = (Map<?, ?>) value;

            // 2. Get the "label" object from the map
            Object labelObj = valueMap.get("label");

            // 3. Check if label is itself a Map (to get the "en" value)
            if (labelObj instanceof Map) {
              Map<?, ?> labelMap = (Map<?, ?>) labelObj;

              // 4. Get the English ("en") value
              Object enValue = labelMap.get("en");

              // 5. Now build your Contentful attribute with the English value
              if (enValue != null) {
                ContentfulAttributeValueDraft.Fields.FieldsBuilder attributeDraftFieldsBuilder =
                    ContentfulAttributeValueDraft.Fields.builder()
                        .attributeValueName(new LocalizedValue<>(enValue.toString()));
                ContentfulAttributeValueDraft contentfulAttributeValueDraft =
                    ContentfulAttributeValueDraft.builder()
                        .fields(attributeDraftFieldsBuilder.build())
                        .build();

                ContentfulAttributeValueEntry valueEntry =
                    (ContentfulAttributeValueEntry)
                        contentfulService.createEntry(contentfulAttributeValueDraft, tenant);

                // Add the created entry to the bulk publish list
                itemsToPublish.add(
                    new BulkPublishRequest.Item(valueEntry.getId(), valueEntry.getVersion()));

                attributeValueLinks.add(new ContentfulContentType(valueEntry.getSys().getId()));
              }
            }
          }
        }
        attributeFieldsBuilder.attributeValues(new LocalizedValue<>(attributeValueLinks));
        ContentfulAttributeDraft contentfulAttributeDraft =
            ContentfulAttributeDraft.builder().fields(attributeFieldsBuilder.build()).build();

        ContentfulAttributeEntry attributeEntry =
            (ContentfulAttributeEntry)
                contentfulService.createEntry(contentfulAttributeDraft, tenant);

        // Add the created entry to the bulk publish list
        itemsToPublish.add(
            new BulkPublishRequest.Item(attributeEntry.getId(), attributeEntry.getVersion()));

        attributeLinks.add(new ContentfulContentType(attributeEntry.getSys().getId()));
      }
    }

    contentfulProductFieldsBuilder.attributes(new LocalizedValue<>(attributeLinks));
    ContentfulProductDraft contentfulProductDraft =
        ContentfulProductDraft.builder().fields(contentfulProductFieldsBuilder.build()).build();

    ContentfulProductEntry productEntry =
        (ContentfulProductEntry)
            contentfulService.createEntryWithCustomEntryId(
                getProductEntryId(
                    commercetoolsProduct.getKey(),
                    commercetoolsProduct.getVersion().toString(),
                    variant.getSku()),
                contentfulProductDraft,
                tenant);

    itemsToPublish.add(
        new BulkPublishRequest.Item(productEntry.getId(), productEntry.getVersion()));
    contentfulService.bulkPublishEntries(itemsToPublish, tenant);
    return productEntry;
  }

  private boolean isValidForSync(
      CommercetoolsProductCatalogData.ProductData.ProductVariant.Attribute attribute,
      boolean isRuleBased) {
    if ("mcpSKU___LOV".equals(attribute.getName())
        || "Fulfiller___LOV".equals(attribute.getName())
        || "Fulfiller_Location___LOV".equals(attribute.getName())) {
      return true;
    }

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

  private String getProductEntryId(String productKey, String version, String variantKey) {
    return productKey + "-" + version + "-" + variantKey;
  }

  LinkedList<?> convertAttributeValues(Object attributeValues) {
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
