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
public class ReindexRequest {
  @NotBlank(message = "Environment cannot be null or empty")
  @Pattern(regexp = "master|stage|dev", message = "Environment must be one of: master, stage, dev")
  @Schema(
      description = "Environment for the content",
      example = "master",
      allowableValues = {"master", "stage", "dev"})
  private String environment;
}
