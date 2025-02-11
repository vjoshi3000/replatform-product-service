package com.tradeprint.product.service.models.pricing.website;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents the details of pricing jurisdiction, including tax rates, tax amounts, and related
 * information.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PriceJurisdictionDetail {

  private String jurisdictionName;
  private String taxRate;
  private String taxAmount;
  private String taxType;
  private String taxAddressType;
  private String taxCode;
  private String messages;
  private Boolean isStandardRate;
  private Boolean exempt;
}
