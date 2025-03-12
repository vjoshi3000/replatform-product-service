package com.tradeprint.product.service.models.contentful;

import java.util.List;
import lombok.Data;

@Data
public class BulkPublishRequest {
  private Entities entities;

  @Data
  public static class Entities {
    private Sys sys = new Sys();
    private List<Item> items;
  }

  @Data
  public static class Sys {
    private String type = "Array";
  }

  @Data
  public static class Item {
    private SysLink sys;

    public Item(String entryId, int version) {
      this.sys = new SysLink(entryId, version);
    }
  }

  @Data
  public static class SysLink {
    private String type = "Link";
    private String linkType = "Entry";
    private String id;
    private int version;

    public SysLink(String id, int version) {
      this.id = id;
      this.version = version;
    }
  }
}
