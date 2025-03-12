package com.tradeprint.product.service.services.factory;

import com.tradeprint.product.service.enums.ProductSyncAction;
import com.tradeprint.product.service.services.sync.ProductSyncService;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Factory class for managing a mapping between {@link ProductSyncAction} enum values (e.g.,
 * SetCurrent, SetActive, SetRetired) and their corresponding {@link ProductSyncService} implementations.
 */
@Component
public class ProductSyncFactory {

    private final Map<ProductSyncAction, ProductSyncService> productSyncServiceMap;

    /**
     * Constructs a ProductSyncFactory with the provided set of ProductSyncService instances.
     *
     * @param productSyncServiceSet Set of ProductSyncService implementations to initialize the factory.
     */
    public ProductSyncFactory(Set<ProductSyncService> productSyncServiceSet) {
        this.productSyncServiceMap = new HashMap<>();
        initializeProductSyncMap(productSyncServiceSet);
    }

    /**
     * Retrieves the ProductSyncService implementation for a given ProductSyncAction.
     *
     * @param action The ProductSyncAction enum for which to retrieve the ProductSyncService.
     * @return The ProductSyncService implementation associated with the given action, or null if not found.
     */
    public ProductSyncService getProductSyncService(ProductSyncAction action) {
        return productSyncServiceMap.get(action);
    }

    /**
     * Initializes the productSyncServiceMap based on the provided set of ProductSyncService instances.
     *
     * @param productSyncServiceSet Set of ProductSyncService instances to populate the map.
     */
    private void initializeProductSyncMap(Set<ProductSyncService> productSyncServiceSet) {
        productSyncServiceSet.forEach(
                service -> productSyncServiceMap.put(service.getAction(), service));
    }
}
