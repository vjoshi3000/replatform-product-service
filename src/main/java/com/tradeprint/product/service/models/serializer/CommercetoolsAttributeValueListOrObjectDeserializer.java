package com.tradeprint.product.service.models.serializer;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.tradeprint.product.service.models.commercetools.CommercetoolsProductAttributeValue;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class CommercetoolsAttributeValueListOrObjectDeserializer
    extends StdDeserializer<List<CommercetoolsProductAttributeValue>> {

  public CommercetoolsAttributeValueListOrObjectDeserializer() {
    super(List.class);
  }

  @Override
  public List<CommercetoolsProductAttributeValue> deserialize(
      JsonParser p, DeserializationContext ctxt) throws IOException {
    JsonNode node = p.getCodec().readTree(p);
    List<CommercetoolsProductAttributeValue> list = new ArrayList<>();
    if (node.isArray()) {
      for (JsonNode elem : (ArrayNode) node) {
        JsonNode labelNode = elem.path("label");
        if (!labelNode.isObject()) {
          continue;
        }
        CommercetoolsProductAttributeValue val =
            p.getCodec().treeToValue(elem, CommercetoolsProductAttributeValue.class);
        list.add(val);
      }
    } else if (node.isObject()) {
      CommercetoolsProductAttributeValue val =
          p.getCodec().treeToValue(node, CommercetoolsProductAttributeValue.class);
      list.add(val);
    }
    return list;
  }
}
