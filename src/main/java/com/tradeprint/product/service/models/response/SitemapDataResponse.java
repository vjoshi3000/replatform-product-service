package com.tradeprint.product.service.models.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@Schema(
    description =
        "Structured data containing all website URLs categorized by page type, used to generate the XML sitemap")
public class SitemapDataResponse {

  @Schema(description = "List of Product page URLs")
  private List<PageItem> products;

  @Schema(description = "List of Category page URLs")
  private List<PageItem> categories;

  @Schema(description = "List of Informational page URLs (e.g., About Us, Contact)")
  private List<PageItem> informational;

  @Schema(description = "Home page URL")
  private List<PageItem> homePage;

  @Data
  @Builder
  @Schema(description = "Details of a single page entry for the sitemap")
  public static class PageItem {

    @Schema(
        description = "The full absolute URL of the page",
        example = "https://www.tradeprint.co.uk/flyers")
    private String url;

    @Schema(
        description = "The last publication date in ISO 8601 format",
        example = "2025-11-20T10:15:30Z")
    private String publishedAt;
  }
}
