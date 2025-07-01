package com.tradeprint.product.service.services.sync.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.tradeprint.product.service.enums.ProductSyncAction;
import com.tradeprint.product.service.exceptions.BusinessException;
import com.tradeprint.product.service.exceptions.ErrorCode;
import com.tradeprint.product.service.models.contentful.*;
import com.tradeprint.product.service.services.contentful.ContentfulService;
import com.tradeprint.product.service.services.sync.ProductSyncLegacyService;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.SneakyThrows;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class CommercetoolsUnpublishSyncService implements ProductSyncLegacyService {
  private final ContentfulService contentfulService;
  private final ObjectMapper objectMapper;

  @Override
  @SneakyThrows
  public List<ContentfulProductEntry> sync(String productKey, Integer version, String tenant) {
    List<ContentfulProductEntry> productEntries =
        contentfulService.getAllProductsByProductKey(productKey, tenant);

    List<BulkUnpublishRequest.Item> itemsToUnpublishAndDelete = new ArrayList<>();

    if (productEntries == null) {
      throw new BusinessException(
          ErrorCode.BAD_REQUEST, "Unsuccessful sync attempt: Product not found in contentful");
    }
    if (!productEntries.isEmpty()) {
      for (ContentfulProductEntry productEntry : productEntries) {
        // Find if product is linked to product page and delete
        ContentfulProductPageEntry contentfulProductPageEntry =
            contentfulService.queryProductPageWithProductId(productEntry.getId(), tenant);
        if (contentfulProductPageEntry != null) {
          // Delete product from product page
          deleteProductFromProductPage(contentfulProductPageEntry, tenant);
        }
        if (productEntry.getAttributes() != null) {
          for (ContentfulContentType attributeContent : productEntry.getAttributes()) {
            ContentfulAttributeEntry attributeEntry =
                (ContentfulAttributeEntry)
                    contentfulService.fetchEntry(attributeContent.getSys().getId(), tenant);
            if (attributeEntry != null) {
              if (attributeEntry.getAttributeValues() != null) {
                for (ContentfulContentType attributeValueContent :
                    attributeEntry.getAttributeValues()) {
                  ContentfulAttributeValueEntry attributeValueEntry =
                      (ContentfulAttributeValueEntry)
                          contentfulService.fetchEntry(
                              attributeValueContent.getSys().getId(), tenant);
                  if (attributeValueEntry != null) {
                    itemsToUnpublishAndDelete.add(
                        new BulkUnpublishRequest.Item(attributeValueEntry.getId()));
                  }
                }
              }
              itemsToUnpublishAndDelete.add(new BulkUnpublishRequest.Item(attributeEntry.getId()));
            }
          }
        }
        itemsToUnpublishAndDelete.add(new BulkUnpublishRequest.Item(productEntry.getId()));
      }
    }

    contentfulService.bulkUnpublishEntries(itemsToUnpublishAndDelete, tenant);

    Thread.sleep(2000);

    // Now loop over this and delete
    for (BulkUnpublishRequest.Item item : itemsToUnpublishAndDelete) {
      contentfulService.deleteEntryByEntryId(item.getSys().getId(), tenant);
    }

    return productEntries;
  }

  @Override
  public ProductSyncAction getAction() {
    return ProductSyncAction.Unpublish;
  }

  void deleteProductFromProductPage(
      ContentfulProductPageEntry contentfulProductPageEntry, String tenant) {
    // Create patch operations to remove the product from the product page
    ArrayNode patchOps = objectMapper.createArrayNode();

    // Prepare the operation to remove the product reference
    ObjectNode removeOp = objectMapper.createObjectNode();
    removeOp.put("op", "remove");
    removeOp.put("path", "/fields/product/en-GB");
    patchOps.add(removeOp);

    // Apply the patch and publish the changes
    if (!patchOps.isEmpty()) {
      contentfulService.patchContentfulEntry(
          contentfulProductPageEntry.getId(),
          patchOps,
          "productPage",
          contentfulProductPageEntry.getVersion(),
          tenant);
    }
  }
}
