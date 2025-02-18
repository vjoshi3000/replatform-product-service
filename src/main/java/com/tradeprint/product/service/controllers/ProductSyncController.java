package com.tradeprint.product.service.controllers;

import com.tradeprint.product.service.models.ProductSyncResponse;
import com.tradeprint.product.service.services.ContentfulSyncService;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v0/tenant/{tenant}")
@AllArgsConstructor
public class ProductSyncController {

  private final ContentfulSyncService productSyncService;

  @PostMapping("/product-sync")
  public ResponseEntity<ProductSyncResponse> syncProduct(
      @RequestParam String productId, @RequestParam Integer version) {

    boolean isSuccessful = productSyncService.syncProduct(productId, version);

    if (isSuccessful) {
      return ResponseEntity.ok(new ProductSyncResponse("Sync successful", true));
    } else {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
          .body(new ProductSyncResponse("Sync failed", false));
    }
  }
}
