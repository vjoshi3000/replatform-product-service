package com.tradeprint.product.service.controllers;

import com.tradeprint.product.service.models.designer.ArtworkDownloadRequest;
import com.tradeprint.product.service.models.designer.ArtworkDownloadResponse;
import com.tradeprint.product.service.models.designer.ArtworkUploadRequest;
import com.tradeprint.product.service.models.designer.ArtworkUploadResponse;
import com.tradeprint.product.service.services.designer.DesignerArtworkService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints backing the online designer "save my design and resume later" flow, migrated from the
 * legacy Magnolia /tp-router/designer endpoints.
 */
@Tag(name = "Designer Artwork")
@RestController
@RequestMapping("/v0/designer")
@AllArgsConstructor
public class DesignerArtworkController {

  private final DesignerArtworkService designerArtworkService;

  @Operation(
      summary = "Ingest a designer proof PDF and return a presigned download URL",
      description =
          "Fetches the proof PDF, stamps a generated artworkId into its metadata, stores the PDF"
              + " in S3 and the design context in DynamoDB, and returns a short-lived presigned"
              + " URL so the browser can download the stamped PDF.")
  @ApiResponses(
      value = {
        @ApiResponse(
            responseCode = "200",
            description = "HTTP Status OK",
            content = @Content(schema = @Schema(implementation = ArtworkDownloadResponse.class))),
        @ApiResponse(
            responseCode = "400",
            description = "Invalid input",
            content = @Content(mediaType = "application/json")),
        @ApiResponse(
            responseCode = "422",
            description = "Proof URL rejected or content is not a valid PDF",
            content = @Content(mediaType = "application/json")),
        @ApiResponse(
            responseCode = "502",
            description = "Proof PDF could not be fetched",
            content = @Content(mediaType = "application/json")),
        @ApiResponse(
            responseCode = "500",
            description = "Server error",
            content = @Content(mediaType = "application/json"))
      })
  @PostMapping(value = "download-artwork", produces = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<ArtworkDownloadResponse> downloadArtwork(
      @RequestBody @Valid ArtworkDownloadRequest request) {
    return ResponseEntity.ok(designerArtworkService.downloadArtwork(request));
  }

  @Operation(
      summary = "Validate a re-uploaded artwork against its stored design context",
      description =
          "Looks up the artwork by the artworkId extracted from the PDF metadata and checks that"
              + " it is within the expiry window, used on the same product and with the same user"
              + " selections. Mismatches return 409 with the original product page URL.")
  @ApiResponses(
      value = {
        @ApiResponse(
            responseCode = "200",
            description = "Artwork is valid; stored details returned",
            content = @Content(schema = @Schema(implementation = ArtworkUploadResponse.class))),
        @ApiResponse(
            responseCode = "400",
            description = "Artwork expired",
            content = @Content(mediaType = "application/json")),
        @ApiResponse(
            responseCode = "404",
            description = "Artwork not found",
            content = @Content(mediaType = "application/json")),
        @ApiResponse(
            responseCode = "409",
            description = "Product or user selection mismatch",
            content = @Content(mediaType = "application/json")),
        @ApiResponse(
            responseCode = "500",
            description = "Server error",
            content = @Content(mediaType = "application/json"))
      })
  @PostMapping(value = "upload-artwork", produces = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<ArtworkUploadResponse> uploadArtwork(
      @RequestBody @Valid ArtworkUploadRequest request) {
    ArtworkUploadResponse response = designerArtworkService.uploadArtwork(request);
    return ResponseEntity.status(response.getStatus()).body(response);
  }
}
