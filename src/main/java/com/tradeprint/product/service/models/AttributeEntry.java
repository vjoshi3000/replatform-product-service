package com.tradeprint.product.service.models;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class AttributeEntry extends ContentfulEntry {

    public String getAttributeName() {
        return getLocalizedField("attributeName", String.class);
    }

    public List<ContentfulLink> getAttributeValues() {
        return getLocalizedListField("attributeValues", ContentfulLink.class);
    }
}
