package com.tradeprint.product.service.models.pricing.website;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Represents a group of pricing details related to delivery. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PriceDeliveryGroup {

  private String deliveryGroupCorrelationId;
  private String eCommerceDeliveryOptionId;
  private PriceShippingDetail shippingDetails;
  private List<PriceItem> items;
  private List<TaxRegistrationIdAssumptions> taxRegistrationIdAssumptions;
  private FreeShippingDetails freeShippingDetails;
  private String shippingPriceStatus;
  private String taxRegistrationId;
}
