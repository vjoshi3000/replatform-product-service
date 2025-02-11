package com.tradeprint.product.service.models.pricing.website;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Represents the application details of a price. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PriceApplies {

  private String type;
  private List<String> appliesTo;
  private PriceFields chargeTotal;
}
