package com.tradeprint.product.service.models.serializer;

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
    JsonNode dataNode = root.has("data") ? root.path("data") : root;

    ContentfulSitemapResponse response = new ContentfulSitemapResponse();

    response.setProductPages(parseCollection(dataNode, "productPageCollection"));
    response.setCategoryPages(parseCollection(dataNode, "categoryPageCollection"));
    response.setInformationalPages(parseCollection(dataNode, "informationalPageCollection"));

    return response;
  }

  private List<SitemapItem> parseCollection(JsonNode parentNode, String collectionName) {
    List<SitemapItem> resultList = new ArrayList<>();

    // Path: data -> collectionName -> items
    JsonNode itemsNode = parentNode.path(collectionName).path("items");

    if (itemsNode.isArray()) {
      for (JsonNode itemNode : itemsNode) {
        if (itemNode.isNull()) continue;

        SitemapItem item = new SitemapItem();

        // 1. Basic Fields
        item.setSlug(itemNode.path("slug").asText(null));
        item.setName(itemNode.path("name").asText(null));

        // 2. Sys Fields (PublishedAt)
        item.setPublishedAt(itemNode.path("sys").path("publishedAt").asText(null));

        // 3. SEO Fields (seo -> seoRobots)
        // Note: .path() is safe; it returns MissingNode if not found, and asText(null) handles it.
        item.setSeoRobots(itemNode.path("seo").path("seoRobots").asText(null));

        // 4. Tags (contentfulMetadata -> tags -> [ {id: "..."} ])
        List<String> tagsList = new ArrayList<>();
        JsonNode tagsNode = itemNode.path("contentfulMetadata").path("tags");

        if (tagsNode.isArray()) {
          for (JsonNode tagNode : tagsNode) {
            if (tagNode.hasNonNull("id")) {
              tagsList.add(tagNode.get("id").asText());
            }
          }
        }
        item.setTags(tagsList);

        // Only add valid items (e.g. must have a slug)
        if (item.getSlug() != null) {
          resultList.add(item);
        }
      }
    }
    return resultList;
  }
}
