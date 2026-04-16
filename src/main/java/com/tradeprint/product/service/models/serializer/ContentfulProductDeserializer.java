package com.tradeprint.product.service.models.serializer;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;
import com.tradeprint.product.service.models.contentful.ContentfulProduct;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class ContentfulProductDeserializer extends JsonDeserializer<ContentfulProduct> {

  @Override
  public ContentfulProduct deserialize(JsonParser jp, DeserializationContext ctxt)
      throws IOException {
    JsonNode root = jp.getCodec().readTree(jp);
    JsonNode productNode = root.path("data").path("product");

    if (productNode.isMissingNode() || productNode.isNull() || productNode.isEmpty()) {
      productNode = root;
    }

    if (productNode.isMissingNode() || productNode.isNull() || productNode.isEmpty()) {
      throw new IOException("Unable to find 'product' node in input JSON");
    }

    ContentfulProduct product = new ContentfulProduct();
    product.setProductName(productNode.path("productName").asText(null));
    product.setProductKey(productNode.path("productKey").asText(null));
    product.setVariantKey(productNode.path("variantKey").asText(null));
    product.setVariantId(productNode.path("variantId").asText(null));
    product.setProductVersion(productNode.path("productVersion").asText(null));
    product.setPopularityIndex(productNode.path("popularityIndex").asInt());

    List<ContentfulProduct.ProductAttribute> attributes = new ArrayList<>();
    JsonNode attrsCollection =
        productNode
            .path("attributesCollection")
            .path("attribute"); // GraphQL alias: attribute: items

    if (attrsCollection.isArray()) {
      for (JsonNode attrNode : attrsCollection) {
        // skip if the node itself is null
        if (attrNode.isNull()) continue;

        JsonNode sys = attrNode.path("sys");
        String attrId = sys.path("id").asText(null);
        String name = attrNode.path("attributeName").asText(null);

        // if both id and name are missing, drop this attribute entirely
        if (attrId == null && name == null) continue;

        ContentfulProduct.ProductAttribute attribute = new ContentfulProduct.ProductAttribute();
        attribute.setAttributeId(attrId);
        attribute.setAttributeAlias(attrNode.path("attributeAlias").asText(null));
        attribute.setAttributeName(name);

        List<ContentfulProduct.ProductAttributeValue> values = new ArrayList<>();
        JsonNode valsCollection =
            attrNode
                .path("attributeValuesCollection")
                .path("attributeValue"); // GraphQL alias: attributeValue: items

        if (valsCollection.isArray()) {
          for (JsonNode valNode : valsCollection) {
            if (valNode.isNull()) continue;

            JsonNode vSys = valNode.path("sys");
            String valId = vSys.path("id").asText(null);
            String valName = valNode.path("attributeValueName").asText(null);

            // skip if both id and name are missing
            if (valId == null && valName == null) continue;

            ContentfulProduct.ProductAttributeValue pav =
                new ContentfulProduct.ProductAttributeValue();
            pav.setAttributeValueId(valId);
            pav.setAttributeValueName(valName);
            pav.setAttributeValueAlias(valNode.path("attributeValueAlias").asText(null));
            values.add(pav);
          }
        }

        attribute.setAttributeValues(values);

        List<ContentfulProduct.AttributeGroup> groups = new ArrayList<>();
        JsonNode groupsCollection =
            attrNode.path("attributeGroupsCollection").path("attributeGroups");

        if (groupsCollection.isArray()) {
          for (JsonNode groupNode : groupsCollection) {
            if (groupNode.isNull()) continue;

            JsonNode gSys = groupNode.path("sys");
            String audienceId = gSys.path("id").asText(null);
            String audienceName = groupNode.path("audienceName").asText(null);

            if (audienceId == null && audienceName == null) continue;

            ContentfulProduct.AttributeGroup group = new ContentfulProduct.AttributeGroup();
            group.setAttributeAudienceId(audienceId);
            group.setAudienceName(audienceName);

            groups.add(group);
          }
        }
        attribute.setAttributeGroups(groups);

        attributes.add(attribute);
      }
    }

    product.setAttributes(attributes);
    return product;
  }
}
