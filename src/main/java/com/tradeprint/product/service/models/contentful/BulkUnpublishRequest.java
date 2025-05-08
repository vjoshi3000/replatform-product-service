package com.tradeprint.product.service.models.contentful;

import lombok.Data;

import java.util.List;

@Data
public class BulkUnpublishRequest {
    private BulkUnpublishRequest.Entities entities;

    @Data
    public static class Entities {
        private BulkUnpublishRequest.Sys sys = new BulkUnpublishRequest.Sys();
        private List<BulkUnpublishRequest.Item> items;
    }

    @Data
    public static class Sys {
        private String type = "Array";
    }

    @Data
    public static class Item {
        private BulkUnpublishRequest.SysLink sys;

        public Item(String entryId) {
            this.sys = new BulkUnpublishRequest.SysLink(entryId);
        }
    }

    @Data
    public static class SysLink {
        private String type = "Link";
        private String linkType = "Entry";
        private String id;

        public SysLink(String id) {
            this.id = id;
        }
    }
}
