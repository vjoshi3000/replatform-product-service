package com.tradeprint.product.service.models.pricing.website;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.tradeprint.product.service.models.config.NameValuePair;
import com.tradeprint.product.service.models.taxexemption.PriceQuoteExemption;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Represents a request for pricing information in the website pricing system. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class WebsitePricingRequest {

  private String accountId;
  private String couponCode;
  private List<NameValuePair> context;
  private String effectiveDateTime;
  private List<String> pricingGroups;
  private PriceAddress billingAddress;
  private List<PriceQuoteExemption> exemptions;
  private List<PriceDeliveryGroup> deliveryGroups;
  private List<ShippingTotals> shippingTotals;
  private List<PriceApplies> additionalChargeTotals;
  private PriceDiscountSource discountSources;
  private List<LoyaltyRewards> customPromotions;
}
