package com.tradeprint.product.service.models.shipping;

import com.fasterxml.jackson.annotation.JsonInclude;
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
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ShipDateRequest {
  private String productKey;
  private Integer quantity;
  private Map<String, String> variableAttributes;
  private String bufferArtworkServiceHours;
  private String bufferProductionHours;
  private String productionTime;
  private String merchantId;
  private String fulfillmentLocationId;
  private String productTypeId;
  private String deliveryDateFromPricing;
  private ShippingAddress address;
  private String requestDateTime;
  private List<String> carrierServiceKeys;
}
