package com.tradeprint.product.service.services;

import static com.tradeprint.product.service.constant.SitemapConstant.DUMMY;
import static com.tradeprint.product.service.constant.SitemapConstant.NO_INDEX;
import static com.tradeprint.product.service.constant.SitemapConstant.TEST;
import static com.tradeprint.product.service.enums.ServiceNames.CONTENTFUL_SERVICE;
import static com.tradeprint.product.service.enums.ServiceNames.LAMBDA_SERVICE;

import com.tradeprint.product.service.clients.retrofit.ContentfulGraphqlClient;
import com.tradeprint.product.service.clients.retrofit.LambdaClient;
import com.tradeprint.product.service.exceptions.RetrofitResponseCodeHandler;
import com.tradeprint.product.service.models.ContentfulSitemapResponse;
import com.tradeprint.product.service.models.ContentfulSitemapResponse.SitemapItem;
import com.tradeprint.product.service.models.response.LambdaResponse;
import com.tradeprint.product.service.models.response.SitemapDataResponse;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import retrofit2.Response;

@Service
@RequiredArgsConstructor
@Slf4j
public class SitemapService {

  private final ContentfulGraphqlClient contentfulClient;
  private final LambdaClient lambdaClient;
  private final RetrofitResponseCodeHandler retrofitErrorHandler;
  private static final String BASE_URL = "https://www.tradeprint.co.uk";
  private static final int BATCH_SIZE = 1000;

  @Value("${sitemap.tenant:tradeprint-prod}")
  private String tenant;

  public SitemapDataResponse getAllSitemapData() {
    log.info("Fetching raw sitemap data from Contentful...");

    List<SitemapItem> products = new ArrayList<>();
    List<SitemapItem> categories = new ArrayList<>();
    List<SitemapItem> infos = new ArrayList<>();
    List<SitemapItem> homePage = new ArrayList<>();

    fetchAllPagesFromContentful(products, categories, infos, homePage);

    return SitemapDataResponse.builder()
        .products(mapToPageItems(products))
        .categories(mapToPageItems(categories))
        .informational(mapToPageItems(infos))
        .homePage(mapToPageItems(homePage))
        .build();
  }

  @SneakyThrows
  public LambdaResponse triggerSitemapGeneration() {
    log.info("Triggering Sitemap Lambda...");
    Response<LambdaResponse> response = lambdaClient.triggerGeneration().execute();
    retrofitErrorHandler.throwErrorIfResponseNotOk(
        response, LAMBDA_SERVICE.getServiceName(), "Failed to trigger lambda");
    log.info("Successfully triggered Sitemap Lambda.");
    return response.body();
  }

  private List<SitemapDataResponse.PageItem> mapToPageItems(List<SitemapItem> items) {
    return items.stream()
        .filter(this::shouldIncludePage)
        .map(
            item ->
                SitemapDataResponse.PageItem.builder()
                    .url(buildFullUrl(item.getSlug()))
                    .publishedAt(item.getPublishedAt())
                    .build())
        .toList();
  }

  /**
   * Filtering Logic: 1. Exclude if seoRobots is missing or contains "noindex" 2. Exclude & Log if
   * tags contain "test" 3. Exclude if name contains "test" or "dummy" (case-insensitive)
   */
  private boolean shouldIncludePage(SitemapItem item) {
    if (item.getSeoRobots() == null) {
      log.info("Excluding page with null seoRobots. Slug: {}", item.getSlug());
      return false;
    }
    if (item.getSeoRobots().contains(NO_INDEX)) {
      return false;
    }

    if (item.getTags() != null && item.getTags().contains(TEST)) {
      log.info("Excluding page with 'test' tag. Slug: {}", item.getSlug());
      return false;
    }

    if (item.getName() != null) {
      String lowerName = item.getName().toLowerCase();
      if (lowerName.contains(TEST) || lowerName.contains(DUMMY)) {
        return false;
      }
    }

    return true;
  }

  private String buildFullUrl(String slug) {
    if (slug == null) return BASE_URL;
    String cleanSlug = slug.startsWith("/") ? slug.substring(1) : slug;
    return BASE_URL + "/" + cleanSlug;
  }

  @SneakyThrows
  private void fetchAllPagesFromContentful(
      List<SitemapItem> products,
      List<SitemapItem> categories,
      List<SitemapItem> infos,
      List<SitemapItem> homePage) {

    int skip = 0;
    boolean hasMore = true;

    while (hasMore) {

      String query =
          String.format(
              "query { "
                  + "  productPageCollection(limit: %d, skip: %d) { "
                  + "    items { slug name sys { publishedAt } seo { seoRobots } contentfulMetadata { tags { id } } } "
                  + "  } "
                  + "  categoryPageCollection(limit: %d, skip: %d) { "
                  + "    items { slug name sys { publishedAt } seo { seoRobots } contentfulMetadata { tags { id } } } "
                  + "  } "
                  + "  informationalPageCollection(limit: %d, skip: %d) { "
                  + "    items { slug name sys { publishedAt } seo { seoRobots } contentfulMetadata { tags { id } } } "
                  + "  } "
                  + "  homePageCollection(limit: %d, skip: %d) { "
                  + "    items { name sys { publishedAt } seo { seoRobots } contentfulMetadata { tags { id } } } "
                  + "  } "
                  + "}",
              BATCH_SIZE, skip, BATCH_SIZE, skip, BATCH_SIZE, skip, BATCH_SIZE, skip);

      Response<ContentfulSitemapResponse> response =
          contentfulClient.fetchSitemapData(tenant, query).execute();
      retrofitErrorHandler.throwErrorIfResponseNotOk(
          response,
          CONTENTFUL_SERVICE.getServiceName(),
          "Failed to fetch pages data from Contentful");

      ContentfulSitemapResponse data = response.body();

      products.addAll(data.getProductPages());
      categories.addAll(data.getCategoryPages());
      infos.addAll(data.getInformationalPages());
      homePage.addAll(data.getHomePage());

      if (data.getProductPages().isEmpty()
          && data.getCategoryPages().isEmpty()
          && data.getInformationalPages().isEmpty()) {
        hasMore = false;
      } else {
        skip += BATCH_SIZE;
      }
    }
  }
}
