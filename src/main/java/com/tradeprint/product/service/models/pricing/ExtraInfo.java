package com.tradeprint.product.service.models.pricing;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "Additional pricing calculation details.")
public class ExtraInfo {

  @Schema(description = "Named pricing expressions used to derive the final price")
  private Map<String, String> expressions;
}
