package com.tradeprint.product.service.models;

import java.util.List;
import java.util.Map;

public class ProductEntry extends ContentfulEntry {

    public String getProductKey() {
        return getLocalizedField("productKey", String.class);
    }

    public String getProductName() {
        return getLocalizedField("productName", String.class);
    }

    public Integer getProductVersion() {
        // If productVersion is also localized; otherwise, you could simply do:
        // return (Integer) fields.get("productVersion");
        return getLocalizedField("productVersion", Integer.class);
    }

    public List<ContentfulLink> getAttributes() {
        return getLocalizedListField("attributes", ContentfulLink.class);
    }
}