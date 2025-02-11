package com.tradeprint.product.service.models.pricing.website;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Represents tax information associated with pricing details. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PriceTaxInfo {

  private String taxRate;
  private List<PriceJurisdictionDetail> jurisdictionDetails;
  private PriceAddress taxAuthority;
  private TaxClassification taxClassification;
  private String applicableTaxRegistrationId;
  private Boolean reverseRuleApplied;
}
