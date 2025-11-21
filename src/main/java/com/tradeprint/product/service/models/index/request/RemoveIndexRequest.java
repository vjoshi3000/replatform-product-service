package com.tradeprint.product.service.models.index.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class RemoveIndexRequest {

  @Schema(description = "ID of the object to be removed from the index", example = "2339732")
  @NotBlank(message = "Object Id cannot be null or empty")
  private String objectId;

  @NotBlank(message = "Environment cannot be null or empty")
  @Pattern(regexp = "master|stage|dev", message = "Environment must be one of: master, stage, dev")
  @Schema(
      description = "Environment for the content",
      example = "master",
      allowableValues = {"master", "stage", "dev"})
  private String environment;
}
