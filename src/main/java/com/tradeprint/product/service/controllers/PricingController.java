package com.tradeprint.product.service.controllers;

import com.tradeprint.product.service.models.pricegrid.PriceGridRequest;
import com.tradeprint.product.service.models.pricegrid.PriceGridResponse;
import com.tradeprint.product.service.models.pricing.PriceQuantityListRequest;
import com.tradeprint.product.service.models.pricing.PriceQuantityListResponse;
import com.tradeprint.product.service.services.factory.PricingServiceFactory;
import com.tradeprint.product.service.services.pricing.PriceQuantityListService;
import com.tradeprint.product.service.services.pricing.PricingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Pricing")
@RestController
@RequestMapping("/v0")
@AllArgsConstructor
public class PricingController {

  private final PricingServiceFactory pricingServiceFactory;
  private final PriceQuantityListService priceQuantityListService;

  @Operation(
      summary = "Endpoint to get price list per service",
      description =
          "This API retrieves the prices for each quantity specified in the payload, considering all available delivery services for the given product.")
  @ApiResponses(
      value = {
        @ApiResponse(
            responseCode = "200",
            description = "HTTP Status OK",
            content = @Content(schema = @Schema(implementation = PriceGridResponse.class))),
        @ApiResponse(
            responseCode = "400",
            description = "Invalid input",
            content = @Content(mediaType = "application/json")),
        @ApiResponse(
            responseCode = "500",
            description = "Server error",
            content = @Content(mediaType = "application/json"))
      })
  @PostMapping(value = "pricing", produces = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<PriceGridResponse> getProductPriceGrid(
      @RequestBody @Valid PriceGridRequest request,
      @RequestParam(required = false, defaultValue = "V5") String priceMode) {
    PricingService pricingService = pricingServiceFactory.getPricingService(priceMode);
    return ResponseEntity.status(HttpStatus.OK).body(pricingService.getPriceGrid(request));
  }

  @Operation(
      summary = "Endpoint to get price list per quantity",
      description = "This API retrieves the prices for each quantity specified in the payload.")
  @ApiResponses(
      value = {
        @ApiResponse(
            responseCode = "200",
            description = "HTTP Status OK",
            content = @Content(schema = @Schema(implementation = PriceGridResponse.class))),
        @ApiResponse(
            responseCode = "400",
            description = "Invalid input",
            content = @Content(mediaType = "application/json")),
        @ApiResponse(
            responseCode = "500",
            description = "Server error",
            content = @Content(mediaType = "application/json"))
      })
  @PostMapping(
      value = "tenants/{tenant}/pricing/v4/priceQuantityList",
      produces = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<PriceQuantityListResponse> getPriceQuantityList(
      @Parameter(
              description = "Tenant identifier",
              examples = {
                @ExampleObject(name = "Tradeprint DEV", value = "tradeprint-dev"),
                @ExampleObject(name = "Tradeprint PROD", value = "tradeprint-prod")
              })
          @PathVariable
          String tenant,
      @RequestBody @Valid PriceQuantityListRequest request) {
    return ResponseEntity.status(HttpStatus.OK)
        .body(priceQuantityListService.getPriceQuantityList(request, tenant));
  }
}
