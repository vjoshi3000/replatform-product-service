package com.tradeprint.product.service.models.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Response object returned by the Sitemap Generation Lambda function")
public class LambdaResponse {

  @Schema(
      description = "The status of the execution",
      example = "success",
      allowableValues = {"success", "error"})
  private String status;

  @Schema(
      description = "A human-readable message describing the result",
      example = "Sitemap generated successfully and uploaded to S3.")
  private String message;

  @Schema(
      description = "Technical details or error stack trace (only present on error)",
      example = "InvalidBucketName: The specified bucket is not valid.")
  private String details;

  @Schema(
      description = "Timestamp of the execution in ISO 8601 format",
      example = "2025-12-18T19:30:00.000Z")
  private String timestamp;
}
