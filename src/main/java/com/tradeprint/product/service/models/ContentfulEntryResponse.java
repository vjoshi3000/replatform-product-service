package com.tradeprint.product.service.models;

import lombok.Data;

@Data
public class ContentfulEntryResponse {
  private Sys sys;

  @Data
  public static class Sys {
    private String id;
    private Integer version;
  }
}
