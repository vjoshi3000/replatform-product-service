package com.tradeprint.product.service.models.pricing;

import com.tradeprint.product.service.models.common.ProductSelection;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Item input request to fetch pricing. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PriceItemDraft {
  private String itemCorrelationId;
  private String id;
  private Integer version;
  private List<ProductSelection> variableSelections;
  private String deliveryOptionId;
}
