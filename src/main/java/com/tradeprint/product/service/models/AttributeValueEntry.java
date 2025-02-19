package com.tradeprint.product.service.models;

public class AttributeValueEntry extends ContentfulEntry {

    public String getAttributeValueName() {
        return getLocalizedField("attributeValueName", String.class);
    }
}
