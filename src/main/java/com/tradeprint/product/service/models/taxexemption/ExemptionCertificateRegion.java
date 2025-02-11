package com.tradeprint.product.service.models.taxexemption;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Represents a geographic region specified in an exemption certificate. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ExemptionCertificateRegion {
  private String countryCode;
  private String state;
  private String city;
  private String postalCode;
}
