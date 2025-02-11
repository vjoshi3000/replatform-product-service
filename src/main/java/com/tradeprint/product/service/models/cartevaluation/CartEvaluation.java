package com.tradeprint.product.service.models.cartevaluation;

import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartEvaluation {
  public String id;
  public String country;
  public String postalCode;
  public Boolean isPOBox;
  public Boolean enablePricing;
  public String merchantId;
  public List<CartEvaluationItem> items;
  public boolean storeTracingRecord;
  public List<CartDeliveryOption> deliveryOptions;
  public Map<String, Link> _links;

  public String getLink() {
    return _links.get("self").getHref();
  }
}
