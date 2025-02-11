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
public class CartDeliveryOption {
  public String id;
  public String name;
  public List<CartDeliveryOptionName> displayNames;
  public List<CartDeliveryOptionItem> items;
  public List<String> tags;
  public List<String> invalidItems;
  public String date;
  public Map<String, Link> _links;

  public String getLink() {
    return _links.get("self").getHref();
  }
}
