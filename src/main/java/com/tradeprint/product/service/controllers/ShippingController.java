package com.tradeprint.product.service.controllers;

import com.tradeprint.product.service.models.shipping.ShippingOptionsRequest;
import com.tradeprint.product.service.models.shipping.ShippingOptionsResponse;
import com.tradeprint.product.service.services.shipping.ShippingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Shipping")
@RestController
@RequestMapping("v0")
@Slf4j
@AllArgsConstructor
public class ShippingController {

  private final ShippingService shippingService;

  @Operation(
      summary = "Get shipping options",
      description = "Retrieves the available shipping options.")
  @ApiResponses(
      value = {
        @ApiResponse(responseCode = "200", description = "Shipping Response"),
        @ApiResponse(responseCode = "500", description = "Server error"),
        @ApiResponse(responseCode = "400", description = "Invalid input")
      })
  @PostMapping("tenants/{tenant}/get-shipping-options")
  public ResponseEntity<ShippingOptionsResponse> getShippingOptions(
      @Parameter(
              description = "Tenant identifier",
              examples = {
                @ExampleObject(name = "Tradeprint DEV", value = "tradeprint-dev"),
                @ExampleObject(name = "Tradeprint PROD", value = "tradeprint-prod")
              })
          @PathVariable
          String tenant,
      @Valid @RequestBody ShippingOptionsRequest shippingOptionsRequest) {

    log.info("Processing get-shipping-options request");
    ShippingOptionsResponse response =
        shippingService.getShippingOptions(shippingOptionsRequest, tenant);
    return ResponseEntity.status(HttpStatus.OK).body(response);
  }
}
