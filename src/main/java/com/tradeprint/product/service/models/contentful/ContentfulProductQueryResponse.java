package com.tradeprint.product.service.models.contentful;

import java.util.List;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ContentfulProductQueryResponse {

private Data data;

@Getter
@Setter
public static class Data {
    private Product product;
}

    @Getter
    @Setter
    public static class Product {
        private String productName;
        private AttributesCollection attributesCollection;
    }

    @Getter
    @Setter
    public static class AttributesCollection {
        private List<Attribute> attribute;
    }

    @Getter
    @Setter
    public static class Attribute {
        private String attributeName;
        private AttributeValuesCollection attributeValuesCollection;
    }

    @Getter
    @Setter
    public static class AttributeValuesCollection {
        private List<AttributeValue> attributeValue;
    }

    @Getter
    @Setter
    public static class AttributeValue {
        private String attributeValueName;
    }
}
