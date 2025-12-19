package com.tradeprint.product.service.controllers;

import com.tradeprint.product.service.enums.ProductSyncAction;
import com.tradeprint.product.service.enums.ProductSyncLegacyAction;
import com.tradeprint.product.service.models.contentful.ContentfulProductEntry;
import com.tradeprint.product.service.models.response.ProductSyncResponse;
import com.tradeprint.product.service.services.factory.ProductSyncFactory;
import com.tradeprint.product.service.services.sync.ProductSyncService;
import com.tradeprint.product.service.services.sync.ProductSyncServiceLegacy;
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
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.util.List;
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
  private final ProductSyncServiceLegacy productSyncServiceLegacy;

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
      @Parameter(
              description = "Tenant identifier",
              schema =
                  @Schema(
                      allowableValues = {"tradeprint-dev", "tradeprint-stage", "tradeprint-prod"}))
          @PathVariable
          String tenant,
      @Parameter(description = "Product Key of the product to be synced", example = "PRD-IS1KJC6U")
          @PathVariable
          String productKey,
      @Parameter(description = "Action to be performed on the product, Either Publish or Unpublish")
          @RequestParam
          ProductSyncLegacyAction action,
      @Parameter(
              description =
                  "Optional variant key of the product to be synced, Pass if u want to sync only a specific variant",
              example = "VAR-LFXXNKDI")
          @RequestParam(required = false)
          String variantKey,
      @Pattern(
              regexp = "master|stage|dev",
              message = "Environment must be one of: master, stage, dev")
          @Parameter(
              description =
                  "Optional Contentful Environment, Pass if u want it to be synced to a specific "
                      + "Environment",
              schema = @Schema(allowableValues = {"master", "stage", "dev"}),
              example = "dev")
          @RequestParam(required = false)
          String environment) {
    ProductSyncResponse response =
        productSyncServiceLegacy.sync(tenant, productKey, action, variantKey, environment);
    return ResponseEntity.ok(response);
  }
}
