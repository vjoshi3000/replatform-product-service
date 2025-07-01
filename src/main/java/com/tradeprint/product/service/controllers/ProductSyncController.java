package com.tradeprint.product.service.controllers;

import com.tradeprint.product.service.enums.ProductSyncAction;
import com.tradeprint.product.service.models.contentful.ContentfulProductEntry;
import com.tradeprint.product.service.models.response.ProductSyncResponse;
import com.tradeprint.product.service.services.factory.ProductSyncFactory;
import com.tradeprint.product.service.services.factory.ProductSyncLegacyFactory;
import com.tradeprint.product.service.services.sync.ProductSyncLegacyService;
import com.tradeprint.product.service.services.sync.ProductSyncService;
import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.util.List;
import java.util.stream.Collectors;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Cms-Sync")
@RestController
@RequestMapping("/v0/tenants/{tenant}/sync")
@AllArgsConstructor
@Validated
public class ProductSyncController {

  private final ProductSyncFactory productSyncFactory;
  private final ProductSyncLegacyFactory productSyncLegacyFactory;

  @Operation(
      summary = "Sync product version in cms (Contentful)",
      description =
          "Synchronizes a product version with the specified action (SetCurrent or SetActive)")
  @ApiResponses(
      value = {
        @ApiResponse(
            responseCode = "200",
            description = "Successful sync",
            content =
                @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = ProductSyncResponse.class),
                    examples = {
                      @ExampleObject(
                          name = "SuccessExample",
                          summary = "Successful product sync",
                          value =
                              "{\"message\": \"Product synced successfully\", \"isSuccessful\": true, \"entryId\": \"12345\"}")
                    }))
      })
  @Hidden
  @PostMapping("/products/{productId}/versions/{version}")
  public ResponseEntity<ProductSyncResponse> syncProduct(
      @PathVariable String tenant,
      @PathVariable String productId,
      @Valid @PathVariable @Positive(message = "Version must be a positive integer")
          Integer version,
      @RequestParam(defaultValue = "SetActive") ProductSyncAction action) {
    ProductSyncService syncService = productSyncFactory.getProductSyncService(action);
    ContentfulProductEntry productEntry = syncService.sync(productId, version, tenant);
    String newProductEntryId = productEntry.getSys().getId();
    return ResponseEntity.ok(
        new ProductSyncResponse("Sync successful", List.of(newProductEntryId), action.toString()));
  }

  @Operation(
      summary = "Sync legacy product in CMS (Contentful) from ctools",
      description = "Synchronizes a legacy product with the specified action (Publish, Unpublish)")
  @ApiResponses(
      value = {
        @ApiResponse(
            responseCode = "200",
            description = "Successful sync",
            content =
                @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = ProductSyncResponse.class),
                    examples = {
                      @ExampleObject(
                          name = "SuccessExample",
                          summary = "Successful product sync",
                          value =
                              "{\"message\": \"Product synced successfully\", \"isSuccessful\": true, \"entryId\": \"12345\"}")
                    }))
      })
  @PostMapping("/legacy-sync/products/{productKey}")
  public ResponseEntity<ProductSyncResponse> syncLegacyProduct(
      @PathVariable String tenant,
      @PathVariable String productKey,
      @Parameter(
              schema =
                  @Schema(
                      allowableValues = {"Publish", "Unpublish"},
                      defaultValue = "Publish"))
          @RequestParam(defaultValue = "Publish")
          ProductSyncAction action) {
    ProductSyncLegacyService productSyncLegacyService =
        productSyncLegacyFactory.getProductSyncLegacyService(action);
    List<ContentfulProductEntry> productEntries =
        productSyncLegacyService.sync(productKey, null, tenant);
    List<String> productEntryIds =
        productEntries.stream().map(entry -> entry.getSys().getId()).collect(Collectors.toList());
    return ResponseEntity.ok(
        new ProductSyncResponse("Sync successful", productEntryIds, action.toString()));
  }
}
