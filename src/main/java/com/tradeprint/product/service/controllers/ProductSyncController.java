package com.tradeprint.product.service.controllers;

import com.tradeprint.product.service.models.ContentfulEntry;
import com.tradeprint.product.service.models.ProductSyncResponse;
import com.tradeprint.product.service.services.ContentfulSyncService;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v0/tenant/{tenant}")
@AllArgsConstructor
public class ProductSyncController {

  private final ContentfulSyncService productSyncService;

  @PostMapping("/products/{productId}/versions/{version}/cms-sync")
  public ResponseEntity<ProductSyncResponse> syncProduct(
      @PathVariable String tenant, @PathVariable String productId, @PathVariable Integer version) {

    ContentfulEntry productEntry = productSyncService.syncProduct(productId, version, tenant);
    String newProductEntryId = productEntry.getSys().getId();
    return ResponseEntity.ok(new ProductSyncResponse("Sync successful", true, newProductEntryId));
  }
}
