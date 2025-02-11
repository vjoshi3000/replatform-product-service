package com.tradeprint.product.service.models.pricegrid;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class PriceGridRequest {

  @Valid
  @NotNull(message = "Product is required")
  @Schema(description = "Product information including key, version, selections, and quantities")
  private DraftProduct product;

  @NotBlank
  @Schema(
      description = "Identifier for the customer's group or tier",
      example = "3b802569-abe3-48d6-bbfa-20e412e09ab7")
  private String customerGroup;

  @Valid
  @NotNull(message = "Address is required")
  @Schema(
      description =
          "Customer address information including country code, postal code, city, and state")
  private DraftAddress address;
}
