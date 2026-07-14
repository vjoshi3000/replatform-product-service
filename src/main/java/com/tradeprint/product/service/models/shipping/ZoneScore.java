package com.tradeprint.product.service.models.shipping;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ZoneScore {
  private String zoneId;
  private String score;
  private List<ShippingInfo> shippngInfoList;
  private ShippingAddress address;
}
