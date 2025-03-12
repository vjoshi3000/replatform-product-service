package com.tradeprint.product.service.models.serializer;

import com.fasterxml.jackson.databind.DeserializationContext;
import com.tradeprint.product.service.models.contentful.ContentfulProduct;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class ContentfulProductDeserializer extends JsonDeserializer<ContentfulProduct> {

    @Override
    public ContentfulProduct deserialize(JsonParser jp, DeserializationContext ctxt) throws IOException {
        JsonNode rootNode = jp.getCodec().readTree(jp);
        ContentfulProduct product = new ContentfulProduct();

        // Navigate to the product node
        JsonNode productNode = rootNode.path("data").path("product");

        // Extract product name
        product.setProductName(productNode.path("productName").asText());

        // Extract attributes
        List<ContentfulProduct.ProductAttribute> attributes = new ArrayList<>();
        JsonNode attributesNode = productNode.path("attributesCollection").path("attribute");

        if (attributesNode.isArray()) {
            for (JsonNode attributeNode : attributesNode) {
                ContentfulProduct.ProductAttribute attribute = new ContentfulProduct.ProductAttribute();
                attribute.setAttributeName(attributeNode.path("attributeName").asText());

                List<String> values = new ArrayList<>();
                JsonNode valuesNode = attributeNode.path("attributeValuesCollection").path("attributeValue");

                if (valuesNode.isArray()) {
                    for (JsonNode valueNode : valuesNode) {
                        values.add(valueNode.path("attributeValueName").asText());
                    }
                }

                attribute.setAttributeValues(values);
                attributes.add(attribute);
            }
        }

        product.setAttributes(attributes);
        return product;
    }
}