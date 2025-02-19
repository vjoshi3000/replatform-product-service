package com.tradeprint.product.service.models;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ContentfulLink {
  private Sys sys;

  public ContentfulLink(String entryId) {
    this.sys = new Sys(entryId);
  }

  @Data
  public static class Sys {
    private String type = "Link";
    private String linkType = "Entry";
    private String id;

    public Sys() {}

    public Sys(String id) {
      this.id = id;
    }
  }
}
