package com.tradeprint.product.service.models.index.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class IndexServiceResponse {

  @Schema(description = "Unique task ID for the indexing operation", example = "123456")
  private Long taskId;

  @Schema(
      description = "Status of the task",
      example = "Success",
      allowableValues = {"Success", "Failure"})
  private String status;

  @Schema(description = "Additional information or error message", example = "Indexing successful")
  private String message;
}
