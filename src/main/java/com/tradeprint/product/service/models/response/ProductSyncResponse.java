package com.tradeprint.product.service.models.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema(description = "Success Response for product sync operation")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductSyncResponse {
  @Schema(description = "Message describing the result", example = "Sync Successful")
  private String message;

  @Schema(
      description = "Entry ID of the product created in contentful",
      example = "JdNUGmpHn5rdAv1M6nI4")
  private List<String> entryId;

  @Schema(description = "Type of action", example = "Publish")
  private String action;
}
