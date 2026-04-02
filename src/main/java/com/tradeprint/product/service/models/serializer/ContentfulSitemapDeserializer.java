package com.tradeprint.product.service.models.serializer;

import static com.tradeprint.product.service.constant.SitemapConstant.CATEGORY_PAGE_COLLECTION;
import static com.tradeprint.product.service.constant.SitemapConstant.CONTENTFUL_METADATA;
import static com.tradeprint.product.service.constant.SitemapConstant.DATA;
import static com.tradeprint.product.service.constant.SitemapConstant.HOME_PAGE_COLLECTION;
import static com.tradeprint.product.service.constant.SitemapConstant.ID;
import static com.tradeprint.product.service.constant.SitemapConstant.INFORMATIONAL_PAGE_COLLECTION;
import static com.tradeprint.product.service.constant.SitemapConstant.ITEMS;
import static com.tradeprint.product.service.constant.SitemapConstant.NAME;
import static com.tradeprint.product.service.constant.SitemapConstant.PRODUCT_PAGE_COLLECTION;
import static com.tradeprint.product.service.constant.SitemapConstant.PUBLISHED_AT;
import static com.tradeprint.product.service.constant.SitemapConstant.SEO;
import static com.tradeprint.product.service.constant.SitemapConstant.SEO_ROBOTS;
import static com.tradeprint.product.service.constant.SitemapConstant.SLUG;
import static com.tradeprint.product.service.constant.SitemapConstant.SYS;
import static com.tradeprint.product.service.constant.SitemapConstant.TAGS;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;
import com.tradeprint.product.service.models.ContentfulSitemapResponse;
import com.tradeprint.product.service.models.ContentfulSitemapResponse.SitemapItem;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class ContentfulSitemapDeserializer extends JsonDeserializer<ContentfulSitemapResponse> {

  @Override
  public ContentfulSitemapResponse deserialize(JsonParser jp, DeserializationContext ctxt)
      throws IOException {
    JsonNode root = jp.getCodec().readTree(jp);

    // Handle potential "data" wrapper if it exists
    JsonNode dataNode = root.has(DATA) ? root.path(DATA) : root;

    ContentfulSitemapResponse response = new ContentfulSitemapResponse();

    response.setProductPages(parseCollection(dataNode, PRODUCT_PAGE_COLLECTION));
    response.setCategoryPages(parseCollection(dataNode, CATEGORY_PAGE_COLLECTION));
    response.setInformationalPages(parseCollection(dataNode, INFORMATIONAL_PAGE_COLLECTION));
    response.setHomePage(parseCollection(dataNode, HOME_PAGE_COLLECTION));

    return response;
  }

  private List<SitemapItem> parseCollection(JsonNode parentNode, String collectionName) {
    List<SitemapItem> resultList = new ArrayList<>();

    // Path: data -> collectionName -> items
    JsonNode itemsNode = parentNode.path(collectionName).path(ITEMS);

    if (itemsNode.isArray()) {
      for (JsonNode itemNode : itemsNode) {
        if (itemNode.isNull()) continue;

        SitemapItem item = new SitemapItem();

        // 1. Basic Fields
        item.setSlug(itemNode.path(SLUG).asText(null));
        item.setName(itemNode.path(NAME).asText(null));

        // 2. Sys Fields (PublishedAt)
        item.setPublishedAt(itemNode.path(SYS).path(PUBLISHED_AT).asText(null));

        // 3. SEO Fields (seo -> seoRobots)
        // Note: .path() is safe; it returns MissingNode if not found, and asText(null) handles it.
        item.setSeoRobots(itemNode.path(SEO).path(SEO_ROBOTS).asText(null));

        // 4. Tags (contentfulMetadata -> tags -> [ {id: "..."} ])
        List<String> tagsList = new ArrayList<>();
        JsonNode tagsNode = itemNode.path(CONTENTFUL_METADATA).path(TAGS);

        if (tagsNode.isArray()) {
          for (JsonNode tagNode : tagsNode) {
            if (tagNode.hasNonNull(ID)) {
              tagsList.add(tagNode.get(ID).asText());
            }
          }
        }
        item.setTags(tagsList);

        // Only add valid items (e.g. must have a slug) or all items from home page collection
        if (item.getSlug() != null || collectionName.equals(HOME_PAGE_COLLECTION)) {
          resultList.add(item);
        }
      }
    }
    return resultList;
  }
}
