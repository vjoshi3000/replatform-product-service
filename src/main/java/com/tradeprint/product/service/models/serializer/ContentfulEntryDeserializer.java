package com.tradeprint.product.service.models.serializer;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;
import com.tradeprint.product.service.exceptions.BusinessException;
import com.tradeprint.product.service.models.contentful.ContentfulAttributeEntry;
import com.tradeprint.product.service.models.contentful.ContentfulAttributeValueEntry;
import com.tradeprint.product.service.models.contentful.ContentfulEntry;
import com.tradeprint.product.service.models.contentful.ContentfulProductEntry;
import java.io.IOException;

public class ContentfulEntryDeserializer extends StdDeserializer<ContentfulEntry> {

  public ContentfulEntryDeserializer() {
    super(ContentfulEntry.class);
  }

  @Override
  public ContentfulEntry deserialize(JsonParser parser, DeserializationContext context)
      throws IOException {
    JsonNode rootNode = parser.getCodec().readTree(parser);
    JsonNode sysNode = rootNode.get("sys");
    JsonNode contentTypeNode = sysNode.get("contentType");
    JsonNode contentTypeSysNode = contentTypeNode.get("sys");
    String contentTypeId = contentTypeSysNode.get("id").asText();

    ObjectMapper mapper = (ObjectMapper) parser.getCodec();

    return switch (contentTypeId) {
      case "product" -> mapper.treeToValue(rootNode, ContentfulProductEntry.class);
      case "attribute" -> mapper.treeToValue(rootNode, ContentfulAttributeEntry.class);
      case "attributeValue" -> mapper.treeToValue(rootNode, ContentfulAttributeValueEntry.class);
      default -> throw new BusinessException("Unknown content type: " + contentTypeId);
    };
  }
}
