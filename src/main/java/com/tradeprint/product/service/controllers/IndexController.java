package com.tradeprint.product.service.controllers;

import com.tradeprint.product.service.models.index.request.AddIndexRequest;
import com.tradeprint.product.service.models.index.request.RemoveIndexRequest;
import com.tradeprint.product.service.models.index.response.IndexServiceResponse;
import com.tradeprint.product.service.services.indexing.IndexingService;
import io.swagger.v3.oas.annotations.Operation;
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
      summary = "Endpoint to index product page in Algolia.",
      description =
          "This API handles indexing in case publish event is triggred on contentful product Page")
  @ApiResponses(
      value = {
        @ApiResponse(
            responseCode = "200",
            description = "Index Added",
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
      @PathVariable String tenant, @RequestBody @Valid AddIndexRequest addIndexRequest) {

    log.info(
        "Processing Algolia index for objectId: {} with searchable set to: {}",
        addIndexRequest.getObjectId(),
        addIndexRequest.getSearchable());
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(indexingService.addIndex(addIndexRequest, tenant));
  }

  @Operation(
      summary = "Remove Index from Algolia",
      description =
          "This API handles indexing in case unpublish and delete event is triggred on contentful product Page")
  @ApiResponses(
      value = {
        @ApiResponse(
            responseCode = "201",
            description = "Index Removed",
            content =
                @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = IndexServiceResponse.class))),
        @ApiResponse(
            responseCode = "400",
            description = "Invalid input",
            content = @Content(mediaType = "application/json")),
        @ApiResponse(
            responseCode = "500",
            description = "Server error",
            content = @Content(mediaType = "application/json"))
      })
  @DeleteMapping("/index")
  @SecurityRequirement(name = "BASIC_AUTH")
  public ResponseEntity<IndexServiceResponse> removeIndexFromAlgolia(
      @PathVariable String tenant, @RequestBody @Valid RemoveIndexRequest removeIndexRequest) {
    log.info("Removing index from Algolia for objectId: {}", removeIndexRequest.getObjectId());
    return ResponseEntity.status(HttpStatus.OK)
        .body(indexingService.removeIndex(removeIndexRequest, tenant));
  }
}
