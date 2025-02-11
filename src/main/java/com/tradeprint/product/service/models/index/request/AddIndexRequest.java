package com.tradeprint.product.service.models.index.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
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
      description = "Flag indicating whether the content is searchable (true or false)",
      type = "boolean",
      example = "true")
  @NotBlank(message = "Searchable flag cannot be null or empty")
  @Pattern(regexp = "true|false", message = "Searchable value must be 'true' or 'false'")
  private String searchable;
}
