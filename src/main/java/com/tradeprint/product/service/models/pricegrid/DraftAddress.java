package com.tradeprint.product.service.models.pricegrid;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class DraftAddress {
  @NotBlank
  @Pattern(regexp = "^[A-Za-z0-9]+$", message = "Postal code must be alphanumeric")
  @Schema(description = "Postal code for the address, alphanumeric only", example = "DD24SW")
  private String postalCode;

  @NotBlank
  @Pattern(regexp = "^[A-Za-z]{2,3}$", message = "Country code must be 2 or 3 uppercase letters")
  @Schema(description = "ISO country code, either 2 or 3 uppercase letters", example = "GB")
  private String countryCode;

  @Schema(description = "City name", example = "Dundee")
  private String city;

  @Schema(description = "State or region", example = "Dundee")
  private String state;
}
