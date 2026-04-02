package com.tradeprint.product.service.models;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.tradeprint.product.service.models.serializer.ContentfulSitemapDeserializer;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;

@Data
@JsonDeserialize(using = ContentfulSitemapDeserializer.class)
public class ContentfulSitemapResponse {

  private List<SitemapItem> productPages = new ArrayList<>();
  private List<SitemapItem> categoryPages = new ArrayList<>();
  private List<SitemapItem> informationalPages = new ArrayList<>();
  private List<SitemapItem> homePage = new ArrayList<>();

  @Data
  public static class SitemapItem {
    private String slug;
    private String publishedAt;
    private String name;
    private String seoRobots;
    private List<String> tags;
  }
}
