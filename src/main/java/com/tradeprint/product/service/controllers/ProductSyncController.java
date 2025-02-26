package com.tradeprint.product.service.controllers;

import com.tradeprint.product.service.models.contentful.ContentfulEntry;
import com.tradeprint.product.service.models.response.ProductSyncResponse;
import com.tradeprint.product.service.services.ProductSyncService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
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

  private final ProductSyncService productSyncService;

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
  @PostMapping("/products/{productId}/versions/{version}")
  public ResponseEntity<ProductSyncResponse> syncProduct(
      @PathVariable String tenant,
      @PathVariable String productId,
      @Valid @PathVariable @Positive(message = "Version must be a positive integer")
          Integer version,
      @RequestParam(required = false, defaultValue = "SetActive")
          @Pattern(
              regexp = "SetCurrent|SetActive",
              message = "Action must be either 'SetCurrent' or 'SetActive'")
          String action) {

    ContentfulEntry productEntry =
        productSyncService.syncProduct(productId, version, action, tenant);
    String newProductEntryId = productEntry.getSys().getId();
    return ResponseEntity.ok(new ProductSyncResponse("Sync successful", true, newProductEntryId));
  }
}
