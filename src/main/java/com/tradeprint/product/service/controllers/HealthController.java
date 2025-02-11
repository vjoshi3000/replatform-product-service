package com.tradeprint.product.service.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Controller class for handling health check endpoints. */
@RestController
@RequestMapping("/health")
public class HealthController {

  /**
   * Simple health check endpoint.
   *
   * @return ResponseEntity with status OK and a message indicating the service is healthy.
   */
  @Operation(
      summary = "Simple healthcheck endpoint",
      description = "Returns the health status of the Product Service",
      tags = "Health",
      responses = {
        @ApiResponse(
            responseCode = "200",
            description = "Service is healthy",
            content =
                @Content(
                    mediaType = "text/plain",
                    schema = @Schema(type = "string", example = "Product Service is healthy")))
      })
  @GetMapping
  public ResponseEntity<String> getHealth() {
    return ResponseEntity.ok("Product Service is healthy");
  }
}
