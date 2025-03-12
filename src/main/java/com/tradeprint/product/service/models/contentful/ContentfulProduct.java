package com.tradeprint.product.service.models.contentful;

import java.util.List;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Data
public class ContentfulProduct {
    // Main product info
    private String productName;
    private List<ProductAttribute> attributes;

    @Getter
    @Setter
    public static class ProductAttribute {
        private String attributeName;
        private List<String> attributeValues;
    }
}
