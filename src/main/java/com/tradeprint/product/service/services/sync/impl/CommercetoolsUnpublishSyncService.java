package com.tradeprint.product.service.services.sync.impl;

import com.tradeprint.product.service.enums.ProductSyncAction;
import com.tradeprint.product.service.exceptions.BusinessException;
import com.tradeprint.product.service.exceptions.ErrorCode;
import com.tradeprint.product.service.models.contentful.*;
import com.tradeprint.product.service.services.contentful.ContentfulService;
import com.tradeprint.product.service.services.sync.ProductSyncService;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.SneakyThrows;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class CommercetoolsUnpublishSyncService implements ProductSyncService {
  private final ContentfulService contentfulService;

  @Override
  @SneakyThrows
  public ContentfulProductEntry sync(String productKey, Integer version, String tenant) {
    List<ContentfulProductEntry> productEntries =
        contentfulService.getAllProductsByProductKey(productKey, tenant);

    List<BulkUnpublishRequest.Item> itemsToUnpublishAndDelete = new ArrayList<>();

    if (productEntries == null) {
      throw new BusinessException(
          ErrorCode.BAD_REQUEST, "Unsuccessful sync attempt: Product not eligible for CMS sync");
    }

    if (!productEntries.isEmpty()) {
      for (ContentfulProductEntry productEntry : productEntries) {
        if (productEntry.getAttributes() != null) {
          for (ContentfulContentType attributeContent : productEntry.getAttributes()) {
            ContentfulAttributeEntry attributeEntry =
                (ContentfulAttributeEntry)
                    contentfulService.fetchEntry(attributeContent.getSys().getId(), tenant);
            if (attributeEntry.getAttributeValues() != null) {
              for (ContentfulContentType attributeValueContent :
                  attributeEntry.getAttributeValues()) {
                ContentfulAttributeValueEntry attributeValueEntry =
                    (ContentfulAttributeValueEntry)
                        contentfulService.fetchEntry(
                            attributeValueContent.getSys().getId(), tenant);
                itemsToUnpublishAndDelete.add(
                    new BulkUnpublishRequest.Item(attributeValueEntry.getId()));
              }
            }
            itemsToUnpublishAndDelete.add(new BulkUnpublishRequest.Item(attributeEntry.getId()));
          }
        }
        itemsToUnpublishAndDelete.add(new BulkUnpublishRequest.Item(productEntry.getId()));
      }
    }

    contentfulService.bulkUnpublishEntries(itemsToUnpublishAndDelete, tenant);

    Thread.sleep(5000);

    // Now loop over this and delete
    for (BulkUnpublishRequest.Item item : itemsToUnpublishAndDelete) {
      contentfulService.deleteEntryByEntryId(item.getSys().getId(), tenant);
    }

    return productEntries.get(0);
  }

  @Override
  public ProductSyncAction getAction() {
    return ProductSyncAction.Unpublish;
  }
}
