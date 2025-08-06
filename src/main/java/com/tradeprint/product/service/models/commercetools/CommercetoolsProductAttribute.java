package com.tradeprint.product.service.models.commercetools;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.tradeprint.product.service.models.serializer.CommercetoolsAttributeValueListOrObjectDeserializer;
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
public class CommercetoolsProductAttribute {

  private String name;

  @JsonDeserialize(using = CommercetoolsAttributeValueListOrObjectDeserializer.class)
  private List<CommercetoolsProductAttributeValue> value;

  private boolean required;
  private boolean variable;
  private boolean selectable;
  private boolean derived;
  private String type;
  private Map<String, String> label;
}
