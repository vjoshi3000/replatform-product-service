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
public class LineItem {
  private String lineItemId;
  private String productId;
  private String productKey;
  private String mcpSku;
  private Integer quantity;
  private String currency;
  private ShippingAddress shipToAddress;
  private List<VariableAttribute> variableAttributes;
  private String bufferArtworkServiceHours;
  private String bufferProductionHours;
  private String productionTime;
  private String merchantId;
  private String promisedArrivalDate;
  private String fulfillmentLocationId;
  private String productTypeId;
}
