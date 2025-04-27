package com.tradeprint.product.service.models.commercetools;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommercetoolsCustomerGroupReference {
  @Builder.Default
  @JsonProperty("typeId")
  private String typeId = "customer-group";

  @JsonProperty("id")
  private String id;

  @JsonProperty("obj")
  private Object obj;
}
