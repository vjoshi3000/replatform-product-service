package com.tradeprint.product.service.models.shipping;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShippingInfo {
  private String shippingMethod;
  private String shippingKey;
  private Double shippingPrice;
  private String promiseArrivalDate;
  private List<String> carrierServiceKey;
  private Boolean timedDelivery;
  private String currency;
  private Double taxRate;
  private Integer taxAmount;
}
