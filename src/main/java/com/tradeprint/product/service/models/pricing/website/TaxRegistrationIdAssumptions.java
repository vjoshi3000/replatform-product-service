package com.tradeprint.product.service.models.pricing.website;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Represents the assumptions related to tax registration IDs. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TaxRegistrationIdAssumptions {

  private String assumption;
  private String vat;
  private String status;
  private String productType;
}
