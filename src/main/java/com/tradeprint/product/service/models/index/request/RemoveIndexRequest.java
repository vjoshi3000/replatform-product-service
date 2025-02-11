package com.tradeprint.product.service.models.index.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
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
}
