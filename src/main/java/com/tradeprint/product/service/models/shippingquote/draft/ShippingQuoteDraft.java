package com.tradeprint.product.service.models.shippingquote.draft;

import com.tradeprint.product.service.models.config.NameValuePair;
import com.tradeprint.product.service.models.taxexemption.PriceQuoteExemption;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShippingQuoteDraft {
  private String accountId;
  private WebsitePricingAddressDraft billingAddress;
  private List<NameValuePair> context;
  private List<String> pricingGroups;
  private List<PriceQuoteExemption> exemptions;
  private List<ShippingDeliveryGroupDraft> deliveryGroups;
}
