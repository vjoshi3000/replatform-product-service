package com.tradeprint.product.service.controllers;

import com.tradeprint.product.service.models.index.request.AddIndexRequest;
import com.tradeprint.product.service.models.index.request.ReindexRequest;
import com.tradeprint.product.service.models.index.response.IndexServiceResponse;
import com.tradeprint.product.service.services.indexing.IndexingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Indexing")
@RestController
@RequestMapping("v0/tenants/{tenant}")
@Slf4j
@AllArgsConstructor
public class IndexController {

  private final IndexingService indexingService;

  @Operation(
      summary = "Index a Product Page in Algolia",
      description =
          "Triggers indexing of a Product Page in Algolia. This is invoked when the product page is published or when any related data changes — such as attribute values, searchable flag changes, or other updates affecting search indexing.")
  @ApiResponses(
      value = {
        @ApiResponse(
            responseCode = "202",
            description = "Request accepted for asynchronous processing",
            content = @Content(schema = @Schema(implementation = IndexServiceResponse.class))),
        @ApiResponse(
            responseCode = "400",
            description = "Invalid input",
            content = @Content(mediaType = "application/json")),
        @ApiResponse(
            responseCode = "500",
            description = "Server error",
            content = @Content(mediaType = "application/json"))
      })
  @PostMapping("/index")
  @SecurityRequirement(name = "BASIC_AUTH")
  public ResponseEntity<IndexServiceResponse> addIndexToAlgolia(
      @Parameter(
              description = "Tenant identifier",
              schema = @Schema(allowableValues = {"tradeprint-dev", "tradeprint-prod"}))
          @PathVariable
          String tenant,
      @RequestBody @Valid AddIndexRequest addIndexRequest) {

    log.info(
        "Processing Algolia index request for objectId={} | contentType={} | environment={}",
        addIndexRequest.getObjectId(),
        addIndexRequest.getContentType(),
        addIndexRequest.getEnvironment());

    indexingService.addIndexAsync(addIndexRequest, tenant);

    return ResponseEntity.status(HttpStatus.ACCEPTED)
        .body(
            IndexServiceResponse.builder()
                .message("Request accepted. Will be processed in 2 minutes.")
                .build());
  }

  @Operation(
      summary = "Remove a Product Page Index from Algolia",
      description =
          "Removes the Algolia index for a Product Page when it is unpublished, deleted, or when related data updates require the entry to be removed.")
  @ApiResponses(
      value = {
        @ApiResponse(
            responseCode = "200",
            description = "Index removed successfully",
            content = @Content(schema = @Schema(implementation = IndexServiceResponse.class))),
        @ApiResponse(
            responseCode = "400",
            description = "Invalid input",
            content = @Content(mediaType = "application/json")),
        @ApiResponse(
            responseCode = "500",
            description = "Server error",
            content = @Content(mediaType = "application/json"))
      })
  @DeleteMapping("/index/{environment}/{objectId}")
  @SecurityRequirement(name = "BASIC_AUTH")
  public ResponseEntity<IndexServiceResponse> removeIndexFromAlgolia(
      @Parameter(
              description = "Tenant identifier",
              schema = @Schema(allowableValues = {"tradeprint-dev", "tradeprint-prod"}))
          @PathVariable
          String tenant,
      @Parameter(
              description = "Environment for the content",
              schema = @Schema(allowableValues = {"master", "stage", "dev"}))
          @PathVariable
          String environment,
      @Parameter(description = "ID of the object to be removed from the index") @PathVariable
          String objectId) {

    log.info(
        "Removing index from Algolia for objectId: {} in environment: {}", objectId, environment);
    return ResponseEntity.status(HttpStatus.OK)
        .body(indexingService.removeIndex(objectId, environment, tenant));
  }

  @Operation(
      summary = "Reindex All Product Pages",
      description =
          "Triggers a full reindex of all Product Pages from Contentful into Algolia. This should be used after major schema changes, attribute updates, or when rebuilding the complete search index.")
  @ApiResponses(
      value = {
        @ApiResponse(
            responseCode = "202",
            description = "Reindexing started",
            content = @Content(schema = @Schema(implementation = IndexServiceResponse.class))),
        @ApiResponse(
            responseCode = "500",
            description = "Server error",
            content = @Content(mediaType = "application/json"))
      })
  @PostMapping("/reindex-all")
  @SecurityRequirement(name = "BASIC_AUTH")
  public ResponseEntity<IndexServiceResponse> reindexAllProductPages(
      @Parameter(
              description = "Tenant identifier",
              schema = @Schema(allowableValues = {"tradeprint-dev", "tradeprint-prod"}))
          @PathVariable
          String tenant,
      @RequestBody @Valid ReindexRequest reindexRequest) {
    log.info("Starting full reindex for tenant {}", tenant);

    IndexServiceResponse response = indexingService.reindexAll(tenant, reindexRequest);

    return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
  }
}
