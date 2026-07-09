package com.tradeprint.product.service.models.pricing;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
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
@Schema(description = "Request payload for the backbone shipping method pricing endpoint.")
public class BackboneShippingMethodPricingRequest {

  @Schema(description = "Price details keyed by quantity")
  private Map<String, QuantityPriceTierDetail> quantityPriceTier;

  @Schema(description = "Product type identifier", example = "2c2f0974-ee25-4963-9708-2d9b41b87e2f")
  private String productTypeId;

  @Schema(description = "Fulfillment location identifier", example = "exnn2px6")
  private String fulfillmentLocationId;

  @Schema(description = "Date and time the request was made")
  private Instant requestDateTime;
}
