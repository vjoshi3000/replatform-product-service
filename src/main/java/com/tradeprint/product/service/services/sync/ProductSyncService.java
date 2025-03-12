package com.tradeprint.product.service.services.sync;

import com.tradeprint.product.service.enums.ProductSyncAction;
import com.tradeprint.product.service.models.contentful.ContentfulProductEntry;

public interface ProductSyncService {

    /**
     * Performs the sync action for a product.
     *
     * @param productId The product ID.
     * @param version The product version.
     * @param tenant The tenant identifier.
     * @return The synced ContentfulProductEntry.
     */
    ContentfulProductEntry sync(String productId, Integer version, String tenant);

    /**
     * Retrieves the specific ProductSyncAction handled by this service.
     *
     * @return The associated ProductSyncAction.
     */
    ProductSyncAction getAction();
}
