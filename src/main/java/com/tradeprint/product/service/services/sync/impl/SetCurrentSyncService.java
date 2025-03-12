package com.tradeprint.product.service.services.sync.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.tradeprint.product.service.enums.ProductSyncAction;
import com.tradeprint.product.service.models.contentful.ContentfulProductEntry;
import com.tradeprint.product.service.services.contentful.ContentfulService;
import com.tradeprint.product.service.services.sync.ProductSyncService;

import org.springframework.stereotype.Service;

@Service
public class SetCurrentSyncService implements ProductSyncService {

    private final ContentfulService contentfulService;

    public SetCurrentSyncService(ContentfulService contentfulService) {
        this.contentfulService = contentfulService;
    }

    @Override
    public ContentfulProductEntry sync(String productId, Integer version, String tenant) {
        ContentfulProductEntry productEntry =
                (ContentfulProductEntry) contentfulService.fetchEntry(
                        generateCustomProductEntryId(productId, String.valueOf(version)), tenant);

        patchProductCurrentVersionToTrue(productEntry, tenant);
        return productEntry;
    }

    @Override
    public ProductSyncAction getAction() {
        return ProductSyncAction.SetCurrent;
    }

    public void patchProductCurrentVersionToTrue(ContentfulProductEntry productEntry, String tenant) {
        ObjectMapper objectMapper = new ObjectMapper();
        ArrayNode productPatchOps = objectMapper.createArrayNode();
        ObjectNode patchOperation = objectMapper.createObjectNode();

        patchOperation.put("op", "add");
        patchOperation.put("path", "/fields/currentVersion/en-GB");
        patchOperation.put("value", true);

        productPatchOps.add(patchOperation);

        contentfulService.patchAndPublishContentfulEntry(productEntry, productPatchOps, tenant);
    }

    private String generateCustomProductEntryId(String productKey, String version) {
        return productKey + "-" + version;
    }

}