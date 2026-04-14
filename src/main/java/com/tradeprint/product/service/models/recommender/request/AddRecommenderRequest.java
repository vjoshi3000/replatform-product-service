package com.tradeprint.product.service.models.recommender.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class AddRecommenderRequest {

  @Schema(
      description = "Unique Identifier for the product or category page",
      type = "string",
      example = "36zx4kHYWa4kqnPki4j3ys")
  @NotBlank(message = "Content Id cannot be null or empty")
  private String contentId;

  @Schema(
      description = "Type of content",
      type = "string",
      allowableValues = {"categoryPage", "productPage"})
  @NotNull(message = "Content type cannot be null or empty")
  private String contentType;

  @Schema(
      description = "Environment for the content",
      example = "master",
      allowableValues = {"master", "stage", "dev"})
  @NotBlank(message = "Environment cannot be null or empty")
  @Pattern(regexp = "master|stage|dev", message = "Environment must be one of: master, stage, dev")
  private String environment;
}
