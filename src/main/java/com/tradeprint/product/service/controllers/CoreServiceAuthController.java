package com.tradeprint.product.service.controllers;

import com.tradeprint.product.service.models.auth.CoreServiceLoginResponse;
import com.tradeprint.product.service.services.auth.CoreServiceAuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import java.io.IOException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Exposes an endpoint to obtain an authentication token from the core-service. */
@RestController
@RequestMapping("/v0")
@Slf4j
public class CoreServiceAuthController {

  private final CoreServiceAuthService coreServiceAuthService;

  public CoreServiceAuthController(CoreServiceAuthService coreServiceAuthService) {
    this.coreServiceAuthService = coreServiceAuthService;
  }

  @Operation(
      summary = "Endpoint to obtain a core-service authentication token",
      description = "Internally logs into the core-service and returns the login response.",
      tags = {"Auth"})
  @ApiResponses(
      value = {
        @ApiResponse(responseCode = "200", description = "Login Response"),
        @ApiResponse(responseCode = "500", description = "Server error")
      })
  @GetMapping("/core-service/token")
  public CoreServiceLoginResponse getCoreServiceToken() throws IOException {
    log.info("Fetching core-service auth token");
    return coreServiceAuthService.login();
  }
}
