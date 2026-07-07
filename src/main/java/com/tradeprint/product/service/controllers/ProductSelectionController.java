package com.tradeprint.product.service.controllers;

import com.fasterxml.jackson.databind.JsonNode;
import com.tradeprint.product.service.models.product.selection.ProductSelectorRequest;
import com.tradeprint.product.service.models.product.selection.ProductSelectorResponse;
import com.tradeprint.product.service.services.selection.ProductSelectionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import java.io.IOException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v0")
@Slf4j
public class ProductSelectionController {

  // TODO: Please Ignore this file. This will soon be deprecated as FE will no longer use this
  // Endpoint.
  private final ProductSelectionService productSelectionService;

  public ProductSelectionController(ProductSelectionService productSelectionService) {
    this.productSelectionService = productSelectionService;
  }

  @Operation(
      summary = "Endpoint to verify Attribute Selection",
      description =
          "The Api validates user selection and sends response based on validation status",
      tags = {"Selection"})
  @ApiResponses(
      value = {
        @ApiResponse(responseCode = "200", description = "Selector Response"),
        @ApiResponse(responseCode = "500", description = "Server error"),
        @ApiResponse(responseCode = "400", description = "Invalid input")
      })
  @PostMapping("/validate/{productId}/versions/{version}")
  public ProductSelectorResponse validateProductSelection(
      @PathVariable String productId,
      @PathVariable String version,
      @RequestBody @Valid ProductSelectorRequest request)
      throws IOException {
    log.info(
        "Validating product selection for productId: {}, productVersion: {}", productId, version);
    return productSelectionService.validateProductSelection(productId, version, request);
  }

  @Operation(
      summary = "Endpoint to get Product Attributes (Expanded)",
      description = "The Api Orchestrates the backbone expanded endpoint",
      tags = {"Selection"})
  @Parameter(name = "tenant", description = "Identifier for the tenant")
  @ApiResponses(
      value = {
        @ApiResponse(responseCode = "200", description = "Expanded Response"),
        @ApiResponse(responseCode = "500", description = "Server error"),
        @ApiResponse(responseCode = "400", description = "Invalid input")
      })
  @GetMapping("/tenants/{tenant}/products/{productKey}/normalized/expanded")
  public JsonNode expandedProductSelection(
      @Parameter(
              description = "Tenant identifier",
              examples = {
                @ExampleObject(name = "Tradeprint DEV", value = "tradeprint-dev"),
                @ExampleObject(name = "Tradeprint PROD", value = "tradeprint-prod")
              })
          @PathVariable
          String tenant,
      @PathVariable String productKey,
      @RequestParam(required = false) String variantId,
      @RequestParam(required = false) Boolean cached,
      @RequestParam(required = false) Boolean staged) {
    log.info(
        "Fetching expanded data for tenant: {}, productKey: {}, variantId: {}, cached: {}, staged: {}",
        tenant,
        productKey,
        variantId,
        cached,
        staged);
    return productSelectionService.expandedProductSelection(
        productKey, variantId, cached, staged, tenant);
  }
}
