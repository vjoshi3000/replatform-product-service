package com.tradeprint.product.service.services.factory;


import com.tradeprint.product.service.enums.ProductSyncAction;
import com.tradeprint.product.service.services.sync.ProductSyncLegacyService;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Factory class for managing a mapping between {@link ProductSyncAction} enum values (e.g.,
 * SetCurrent, SetActive, SetRetired) and their corresponding {@link ProductSyncLegacyService}
 * implementations.
 */
@Component
public class ProductSyncLegacyFactory {
    private final Map<ProductSyncAction, ProductSyncLegacyService> productSyncLegacyServiceMap;

    /**
     * Constructs a ProductSyncLegacyFactory with the provided set of ProductSyncLegacyService instances.
     *
     * @param productSyncLegacyServiceSet Set of ProductSyncLegacyService implementations to initialize the
     *     factory.
     */
    public ProductSyncLegacyFactory(Set<ProductSyncLegacyService> productSyncLegacyServiceSet) {
        this.productSyncLegacyServiceMap = new HashMap<>();
        initializeProductSyncMap(productSyncLegacyServiceSet);
    }

    /**
     * Retrieves the ProductSyncLegacyService implementation for a given ProductSyncLegacyAction.
     *
     * @param action The ProductSyncAction enum for which to retrieve the ProductSyncLegacyService.
     * @return The ProductSyncLegacyService implementation associated with the given action, or null if not
     *     found.
     */
    public ProductSyncLegacyService getProductSyncLegacyService(ProductSyncAction action) {
        return productSyncLegacyServiceMap.get(action);
    }

    /**
     * Initializes the productSyncServiceMap based on the provided set of ProductSyncService
     * instances.
     *
     * @param productSyncLegacyServiceSet Set of ProductSyncService instances to populate the map.
     */
    private void initializeProductSyncMap(Set<ProductSyncLegacyService> productSyncLegacyServiceSet) {
        productSyncLegacyServiceSet.forEach(
                service -> productSyncLegacyServiceMap.put(service.getAction(), service));
    }
}
