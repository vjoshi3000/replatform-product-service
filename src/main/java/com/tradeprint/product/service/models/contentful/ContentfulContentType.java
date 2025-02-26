package com.tradeprint.product.service.models.contentful;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ContentfulContentType {
  private Sys sys;

  public ContentfulContentType(String entryId) {
    this.sys = new Sys(entryId);
  }

  @Data
  @NoArgsConstructor
  public static class Sys {
    private String type = "Link";
    private String linkType = "Entry";
    private String id;

    public Sys(String id) {
      this.id = id;
    }
  }
}
