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
public class LineItemScore {
  private String productKey;
  private String lineItemId;
  private List<ZoneScore> zonescore;
  private String fulfillmentLocationId;
  private String productTypeId;
}
