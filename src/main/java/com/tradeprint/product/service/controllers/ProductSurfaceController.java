package com.tradeprint.product.service.controllers;

import com.fasterxml.jackson.databind.JsonNode;
import com.tradeprint.product.service.exceptions.ApiError;
import com.tradeprint.product.service.services.surface.ProductSurfaceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v0")
@RequiredArgsConstructor
@Slf4j
public class ProductSurfaceController {

  private final ProductSurfaceService productSurfaceService;

  @Operation(
      summary = "Get the calculated surface set for a product selection",
      description =
          "Resolves the backbone config url for the given selection payload, follows the returned "
              + "validation resource and returns its first calculated surface set verbatim. "
              + "Migrated from the Magnolia CMS module's POST /products/{productIdOrKey}/v2 endpoint.",
      tags = {"Selection"})
  @ApiResponses(
      value = {
        @ApiResponse(
            responseCode = "200",
            description = "Calculated surface set",
            content = @Content(mediaType = "application/json")),
        @ApiResponse(
            responseCode = "500",
            description =
                "Server error, including upstream responses missing the validationUri or "
                    + "calculatedSurfaceSet links",
            content =
                @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = ApiError.class))),
        @ApiResponse(
            responseCode = "400",
            description = "Invalid input",
            content =
                @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = ApiError.class)))
      })
  @PostMapping("/tenants/{tenant}/products/{productIdOrKey}/v2")
  public JsonNode getCalculatedSurfaceSet(
      @Parameter(
              description = "Tenant identifier",
              examples = {
                @ExampleObject(name = "Tradeprint DEV", value = "tradeprint-dev"),
                @ExampleObject(name = "Tradeprint PROD", value = "tradeprint-prod")
              })
          @PathVariable
          String tenant,
      @Parameter(description = "Backbone product id or key") @PathVariable String productIdOrKey,
      @RequestBody JsonNode selection) {
    log.info(
        "Fetching calculated surface set for tenant: {}, productIdOrKey: {}",
        tenant,
        productIdOrKey);
    return productSurfaceService.getCalculatedSurfaceSet(productIdOrKey, selection, tenant);
  }
}
