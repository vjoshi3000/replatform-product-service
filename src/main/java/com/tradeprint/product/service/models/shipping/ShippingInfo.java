package com.tradeprint.product.service.models.shipping;

import com.fasterxml.jackson.annotation.JsonProperty;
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

  @JsonProperty("carrierServiceKey")
  private List<String> carrierServiceKeys;

  private Boolean timedDelivery;
  private String currency;
  private Double taxRate;
  private Integer taxAmount;
}
