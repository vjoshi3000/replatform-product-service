package com.tradeprint.product.service.services.sync.impl;

import com.tradeprint.product.service.enums.ProductSyncAction;
import com.tradeprint.product.service.exceptions.BusinessException;
import com.tradeprint.product.service.exceptions.ErrorCode;
import com.tradeprint.product.service.models.contentful.ContentfulAttributeEntry;
import com.tradeprint.product.service.models.contentful.ContentfulAttributeValueEntry;
import com.tradeprint.product.service.models.contentful.ContentfulContentType;
import com.tradeprint.product.service.models.contentful.ContentfulProductEntry;
import com.tradeprint.product.service.services.contentful.ContentfulService;
import com.tradeprint.product.service.services.sync.ProductSyncService;
import java.util.List;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class CommercetoolsUnpublishSyncService implements ProductSyncService {
  private final ContentfulService contentfulService;

  @Override
  public ContentfulProductEntry sync(String productKey, Integer version, String tenant) {
    List<ContentfulProductEntry> productEntries =
        contentfulService.getAllProductsByProductKey(productKey, tenant);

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
                contentfulService.deleteEntryByEntryId(
                    attributeValueEntry.getId(), attributeValueEntry.getVersion(), tenant);
              }
            }
            contentfulService.deleteEntryByEntryId(
                attributeEntry.getId(), attributeEntry.getVersion(), tenant);
          }
        }
        contentfulService.deleteEntryByEntryId(
            productEntry.getId(), productEntry.getVersion(), tenant);
      }
    }

    return productEntries.get(0);
  }

  @Override
  public ProductSyncAction getAction() {
    return ProductSyncAction.Unpublish;
  }
}
