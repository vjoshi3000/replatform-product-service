package com.tradeprint.product.service.models.taxexemption;

import lombok.Builder;
import lombok.Data;

/**
 * Represents an exemption applied to a price quote, including the exemption ID and associated
 * certificate region.
 */
@Data
@Builder
public class PriceQuoteExemption {
  private String exemptionId;
  private ExemptionCertificateRegion exemptionCertificateRegion;
}
