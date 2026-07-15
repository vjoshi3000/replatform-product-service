package com.tradeprint.product.service.models.shipping;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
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
  @NotBlank private String lineItemId;

  private String productId;

  @NotBlank private String productKey;

  @NotBlank private String mcpSku;

  @NotNull private Integer quantity;

  private String currency;

  @NotNull private ShippingAddress shipToAddress;

  @NotEmpty private List<VariableAttribute> variableAttributes;

  private String bufferArtworkServiceHours;
  private String bufferProductionHours;
  private String productionTime;
  private String merchantId;
  private String promisedArrivalDate;
  private String fulfillmentLocationId;
  private String productTypeId;
}
