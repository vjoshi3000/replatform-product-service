package com.tradeprint.product.service.controllers;

import com.tradeprint.product.service.models.EnvironmentRequest;
import com.tradeprint.product.service.models.recommender.request.AddRecommenderRequest;
import com.tradeprint.product.service.models.recommender.response.RecommenderServiceResponse;
import com.tradeprint.product.service.services.recommender.RecommenderService;
import com.tradeprint.product.service.utils.ContentfulTenantResolver;
import io.swagger.v3.oas.annotations.Hidden;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Recommender")
@RestController
@RequestMapping("v0")
@AllArgsConstructor
public class RecommenderController {

  private final RecommenderService recommenderService;

  @Operation(
      summary = "Add Product/Category Page to Recommender",
      description =
          "Adds product/category page to recommender for a given page. This is invoked when product/category page is published from Contentful and later our recommendations are created/updated.")
  @ApiResponses(
      value = {
        @ApiResponse(
            responseCode = "200",
            description = "Success",
            content =
                @Content(schema = @Schema(implementation = RecommenderServiceResponse.class))),
        @ApiResponse(
            responseCode = "400",
            description = "Invalid input",
            content = @Content(mediaType = "application/json")),
        @ApiResponse(
            responseCode = "500",
            description = "Internal Server error",
            content = @Content(mediaType = "application/json"))
      })
  @PutMapping("/recommender")
  @SecurityRequirement(name = "BASIC_AUTH")
  public ResponseEntity<RecommenderServiceResponse> addRecommendation(
      @RequestBody @Valid AddRecommenderRequest addRecommenderRequest) {

    String tenant = ContentfulTenantResolver.resolveTenant(addRecommenderRequest.getEnvironment());

    return ResponseEntity.status(HttpStatus.OK)
        .body(recommenderService.addRecommendation(addRecommenderRequest, tenant));
  }

  @Operation(
      summary = "Remove Product/Category from Recommender",
      description =
          "Removes product/category page from recommender for a given page. This is invoked when product/category page is unpublished from Contentful.")
  @ApiResponses(
      value = {
        @ApiResponse(
            responseCode = "200",
            description = "Success",
            content =
                @Content(schema = @Schema(implementation = RecommenderServiceResponse.class))),
        @ApiResponse(
            responseCode = "500",
            description = "Internal Server error",
            content = @Content(mediaType = "application/json"))
      })
  @DeleteMapping("/recommender/{environment}/{contentType}/{contentId}")
  @SecurityRequirement(name = "BASIC_AUTH")
  public ResponseEntity<RecommenderServiceResponse> removeRecommendation(
      @Parameter(
              description = "Environment for the content",
              schema = @Schema(allowableValues = {"master", "stage", "dev"}))
          @PathVariable
          String environment,
      @Parameter(
              description = "Content type (productPage or categoryPage)",
              schema = @Schema(allowableValues = {"productPage", "categoryPage"}))
          @PathVariable
          String contentType,
      @Parameter(description = "ID of the content whose recommendations should be removed")
          @PathVariable
          String contentId) {

    String tenant = ContentfulTenantResolver.resolveTenant(environment);
    return ResponseEntity.status(HttpStatus.OK)
        .body(recommenderService.removeRecommendation(contentType, contentId, environment, tenant));
  }

  @Operation(
      summary = "Send All Product and Category Pages to Recommender",
      description =
          "Fetches all product and category pages from Contentful and sends them to the recommender system. "
              + "This operation is used to sync recommendation data after bulk updates, schema changes, or data inconsistencies.")
  @ApiResponses(
      value = {
        @ApiResponse(
            responseCode = "202",
            description = "Sync started",
            content =
                @Content(schema = @Schema(implementation = RecommenderServiceResponse.class))),
        @ApiResponse(
            responseCode = "500",
            description = "Internal Server error",
            content = @Content(mediaType = "application/json"))
      })
  @Hidden
  @PostMapping("/recommender/sync-all")
  public ResponseEntity<RecommenderServiceResponse> syncAllProductAndCategoryPages(
      @RequestBody @Valid EnvironmentRequest request) {

    String tenant = ContentfulTenantResolver.resolveTenant(request.getEnvironment());

    new Thread(
            () -> {
              recommenderService.syncAllPages(tenant, request.getEnvironment());
            })
        .start();

    return ResponseEntity.status(HttpStatus.ACCEPTED)
        .body(new RecommenderServiceResponse("Sync started"));
  }
}
