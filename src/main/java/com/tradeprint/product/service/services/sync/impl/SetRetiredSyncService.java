package com.tradeprint.product.service.services.sync.impl;
import com.tradeprint.product.service.enums.ProductSyncAction;
import com.tradeprint.product.service.models.contentful.ContentfulProductEntry;
import com.tradeprint.product.service.services.contentful.ContentfulService;
import com.tradeprint.product.service.services.sync.ProductSyncService;

import org.springframework.stereotype.Service;

@Service
public class SetRetiredSyncService implements ProductSyncService {

    private final ContentfulService contentfulService;

    public SetRetiredSyncService(ContentfulService contentfulService) {
        this.contentfulService = contentfulService;
    }

    @Override
    public ContentfulProductEntry sync(String productId, Integer version, String tenant) {
        ContentfulProductEntry productEntry = contentfulService.getProductByProductKey(productId, tenant);
        //TODO: Implement retired Action
            return null;
    }

    @Override
    public ProductSyncAction getAction() {
        return ProductSyncAction.SetRetired;
    }
}
