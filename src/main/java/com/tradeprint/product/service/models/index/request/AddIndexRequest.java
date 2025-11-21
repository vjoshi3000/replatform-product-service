package com.tradeprint.product.service.models.index.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.tradeprint.product.service.enums.ContentfulContentType;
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
public class AddIndexRequest {

  @Schema(
      description = "Unique Identifier for the content present in Contentful",
      type = "string",
      example = "3i4ig640eiyeTCZFLiJgeS")
  @NotBlank(message = "Object Id cannot be null or empty")
  private String objectId;

  @Schema(
      description = "Contentful content type",
      example = "productPage",
      allowableValues = {
        "productPage",
        "searchableContent",
        "product",
        "attribute",
        "attributeValue",
        "seo"
      })
  @NotNull(message = "Content type cannot be null")
  private ContentfulContentType contentType;

  @NotBlank(message = "Environment cannot be null or empty")
  @Pattern(regexp = "master|stage|dev", message = "Environment must be one of: master, stage, dev")
  @Schema(
      description = "Environment for the content",
      example = "master",
      allowableValues = {"master", "stage", "dev"})
  private String environment;
}
