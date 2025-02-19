package com.tradeprint.product.service.models;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;


import java.io.IOException;
import java.lang.reflect.Type;

public class ContentfulEntryDeserializer extends StdDeserializer<ContentfulEntry> {

    public ContentfulEntryDeserializer() {
        super(ContentfulEntry.class);
    }

    @Override
    public ContentfulEntry deserialize(
            JsonParser parser,
            DeserializationContext context
    ) throws IOException, JsonProcessingException {
        JsonNode rootNode = parser.getCodec().readTree(parser);
        JsonNode sysNode = rootNode.get("sys");
        JsonNode contentTypeNode = sysNode.get("contentType");
        JsonNode contentTypeSysNode = contentTypeNode.get("sys");
        String contentTypeId = contentTypeSysNode.get("id").asText();

        ObjectMapper mapper = (ObjectMapper) parser.getCodec();

        switch (contentTypeId) {
            case "product":
                return mapper.treeToValue(rootNode, ProductEntry.class);
            case "attribute":
                return mapper.treeToValue(rootNode, AttributeEntry.class);
            case "attributeValue":
                return mapper.treeToValue(rootNode, AttributeValueEntry.class);
            default:
                throw new IllegalArgumentException("Unknown content type: " + contentTypeId);
        }
    }
}