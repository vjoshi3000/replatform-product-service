package com.tradeprint.product.service.models.pricing.website;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Represents detailed information about a delivery method and its pricing. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PriceDeliveryMethodDetail {

  private String displayMessage;
  private String detailsMessage;
  private String expirationMessage;
  private String staticLegalCopy;
}
