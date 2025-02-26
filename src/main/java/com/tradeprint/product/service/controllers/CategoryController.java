package com.tradeprint.product.service.controllers;

import com.tradeprint.product.service.models.commercetools.Category;
import com.tradeprint.product.service.services.CategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Category")
@RestController
@AllArgsConstructor
@RequestMapping("v0/tenants/{tenant}")
public class CategoryController {

  private final CategoryService categoryService;

  @Operation(
      summary = "Fetch category with ancestors",
      description = "This API fetches category from commercetools along with all his ancestors")
  @Parameters({
    @Parameter(name = "tenant", description = "tenant key"),
    @Parameter(name = "categoryId", description = "category id")
  })
  @ApiResponses(
      value = {
        @ApiResponse(
            responseCode = "200",
            description = "Category Fetches Successfully",
            content =
                @Content(
                    mediaType = "application/json",
                    schema =
                        @Schema(
                            description = "Map of category level and name",
                            example =
                                "{\"Category1\":\"Test2\",\"Category2\":\"Test123\",\"Category3\":\"FlyersTest\"}"))),
        @ApiResponse(
            responseCode = "404",
            description = "Category not found",
            content = @Content(mediaType = "application/json")),
        @ApiResponse(
            responseCode = "500",
            description = "Server error",
            content = @Content(mediaType = "application/json"))
      })
  @GetMapping("/categories/{categoryId}")
  public Category[] getCategoryWithAncestors(
      @PathVariable String tenant, @PathVariable String categoryId) {
    return categoryService.getCategoryWithAncestors(tenant, categoryId);
  }
}
