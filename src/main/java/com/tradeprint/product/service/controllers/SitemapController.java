package com.tradeprint.product.service.controllers;

import com.tradeprint.product.service.models.response.LambdaResponse;
import com.tradeprint.product.service.models.response.SitemapDataResponse;
import com.tradeprint.product.service.services.SitemapService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Sitemap")
@RestController
@RequestMapping("/v0/sitemap")
@RequiredArgsConstructor
public class SitemapController {

  private final SitemapService sitemapService;

  @Operation(
      summary = "Get Sitemap Data JSON",
      description =
          "Returns a JSON list of all pages with full URLs and publish dates. Used by Lambda to generate XML.")
  @GetMapping(value = "/data", produces = MediaType.APPLICATION_JSON_VALUE)
  @SecurityRequirement(name = "BASIC_AUTH")
  public ResponseEntity<SitemapDataResponse> getSitemapData() {
    return ResponseEntity.ok(sitemapService.getAllSitemapData());
  }

  @Operation(
      summary = "Trigger Sitemap Update",
      description = "Triggers the external Lambda function to regenerate the sitemap.xml.")
  @PostMapping(value = "/generate")
  @SecurityRequirement(name = "BASIC_AUTH")
  public ResponseEntity<LambdaResponse> triggerSitemapGeneration() {
    LambdaResponse response = sitemapService.triggerSitemapGeneration();
    return ResponseEntity.ok(response);
  }
}
