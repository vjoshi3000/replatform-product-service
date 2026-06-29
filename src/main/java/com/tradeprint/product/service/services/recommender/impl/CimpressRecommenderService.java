package com.tradeprint.product.service.services.recommender.impl;

import static com.tradeprint.product.service.constant.ContentfulConstant.BADGE_COLOUR_VARIANT;
import static com.tradeprint.product.service.constant.ContentfulConstant.BADGE_PROMOTION_END_DATE;
import static com.tradeprint.product.service.constant.ContentfulConstant.BADGE_PROMOTION_START_DATE;
import static com.tradeprint.product.service.constant.ContentfulConstant.BADGE_TEXT;
import static com.tradeprint.product.service.constant.ContentfulConstant.CALLOUT;
import static com.tradeprint.product.service.constant.ContentfulConstant.CATEGORY_PAGE_CONTENT_TYPE;
import static com.tradeprint.product.service.constant.ContentfulConstant.CATEGORY_PAGE_RESPONSE_KEY;
import static com.tradeprint.product.service.constant.ContentfulConstant.CONTENTFUL_METADATA;
import static com.tradeprint.product.service.constant.ContentfulConstant.DISPLAY_NAME;
import static com.tradeprint.product.service.constant.ContentfulConstant.ID;
import static com.tradeprint.product.service.constant.ContentfulConstant.NAME;
import static com.tradeprint.product.service.constant.ContentfulConstant.PRODUCT_PAGE_CONTENT_TYPE;
import static com.tradeprint.product.service.constant.ContentfulConstant.PRODUCT_PAGE_RESPONSE_KEY;
import static com.tradeprint.product.service.constant.ContentfulConstant.PUBLISHED;
import static com.tradeprint.product.service.constant.ContentfulConstant.SEARCHABLE_CONTENT;
import static com.tradeprint.product.service.constant.ContentfulConstant.TAGS;
import static com.tradeprint.product.service.constant.ProductConstant.EN;
import static com.tradeprint.product.service.constant.ServiceNames.RECOMMENDER_SERVICE;
import static com.tradeprint.product.service.constant.SitemapConstant.DATA;
import static com.tradeprint.product.service.constant.SitemapConstant.DEMO;
import static com.tradeprint.product.service.constant.SitemapConstant.DUMMY;
import static com.tradeprint.product.service.constant.SitemapConstant.ITEMS;
import static com.tradeprint.product.service.constant.SitemapConstant.REVIEW;
import static com.tradeprint.product.service.constant.SitemapConstant.TEST;

import com.tradeprint.product.service.clients.retrofit.RecommenderClient;
import com.tradeprint.product.service.exceptions.BusinessException;
import com.tradeprint.product.service.exceptions.ErrorCode;
import com.tradeprint.product.service.exceptions.RetrofitResponseCodeHandler;
import com.tradeprint.product.service.models.CalloutBadge;
import com.tradeprint.product.service.models.recommender.cimpress.BulkSyncCategoryRecommenderRequest;
import com.tradeprint.product.service.models.recommender.cimpress.BulkSyncProductRecommenderRequest;
import com.tradeprint.product.service.models.recommender.cimpress.RecommenderRequest;
import com.tradeprint.product.service.models.recommender.request.AddRecommenderRequest;
import com.tradeprint.product.service.models.recommender.response.RecommenderServiceResponse;
import com.tradeprint.product.service.services.contentful.ContentfulService;
import com.tradeprint.product.service.services.recommender.RecommenderService;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONArray;
import org.json.JSONObject;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import retrofit2.Response;

@Service("recommenderService")
@Slf4j
@RequiredArgsConstructor
@Primary
public class CimpressRecommenderService implements RecommenderService {

  private final RecommenderClient recommenderClient;
  private final ContentfulService contentfulService;
  private final RetrofitResponseCodeHandler retrofitResponseCodeHandler;

  @SneakyThrows
  public RecommenderServiceResponse addRecommendation(
      AddRecommenderRequest request, String tenant) {
    log.info(
        "Adding recommendations for contentType: {} | contentId: {} | environment: {} | tenant: {}",
        request.getContentType(),
        request.getContentId(),
        request.getEnvironment(),
        tenant);

    JSONObject contentfulEntry =
        contentfulService.queryEntryByContentType(
            request.getContentId(), request.getContentType(), tenant);
    if (contentfulEntry == null
        || !contentfulEntry.has(DATA)
        || contentfulEntry.get(DATA) == null) {
      throw new IllegalArgumentException(
          "Invalid Contentful entry data for objectId: " + request.getContentId());
    }

    JSONObject data = contentfulEntry.getJSONObject(DATA);
    JSONObject pageData = data.optJSONObject(PRODUCT_PAGE_RESPONSE_KEY);
    if (pageData == null) pageData = data.optJSONObject(CATEGORY_PAGE_RESPONSE_KEY);
    if (pageData == null) {
      throw new IllegalArgumentException(
          "Neither ProductPage nor CategoryPage data is available for objectId: "
              + request.getContentId());
    }

    if (!shouldSendPageToRecommender(pageData)) {
      throw new BusinessException(
          ErrorCode.UNPROCESSABLE_ENTITY,
          String.format(
              "Recommender sync skipped | contentType: %s | contentId: %s | reason: test/dummy/review/demo page or test tag",
              request.getContentType(), request.getContentId()));
    }

    if (pageData.optJSONObject(SEARCHABLE_CONTENT) == null) {
      throw new BusinessException(
          ErrorCode.UNPROCESSABLE_ENTITY,
          String.format(
              "Searchable content is missing | contentType: %s | contentId: %s",
              request.getContentType(), request.getContentId()));
    }

    RecommenderRequest.RecommenderRequestBuilder requestBuilder =
        RecommenderRequest.builder()
            .action(PUBLISHED)
            .locale(EN)
            .calloutBadge(buildCalloutBadge(pageData));

    switch (request.getContentType()) {
      case PRODUCT_PAGE_CONTENT_TYPE:
        requestBuilder.itemId(request.getContentId());
        break;
      case CATEGORY_PAGE_CONTENT_TYPE:
        requestBuilder.categoryId(request.getContentId());
        break;
    }

    RecommenderRequest recommenderRequest = requestBuilder.build();

    Response<RecommenderServiceResponse> response;

    if (PRODUCT_PAGE_CONTENT_TYPE.equals(request.getContentType())) {
      response =
          recommenderClient.putProductPageEntryToRecommender(recommenderRequest, tenant).execute();
    } else if (CATEGORY_PAGE_CONTENT_TYPE.equals(request.getContentType())) {
      response =
          recommenderClient.putCategoryPageEntryToRecommender(recommenderRequest, tenant).execute();
    } else {
      return RecommenderServiceResponse.builder()
          .message("Unsupported content type: " + request.getContentType())
          .build();
    }

    retrofitResponseCodeHandler.throwErrorIfResponseNotOk(
        response,
        RECOMMENDER_SERVICE,
        "Failed to add "
            + request.getContentType()
            + " entry to recommender by entry id "
            + request.getContentId());
    return response.body();
  }

  @SneakyThrows
  public RecommenderServiceResponse removeRecommendation(
      String contentType, String contentId, String environment, String tenant) {
    log.info(
        "Removing recommendations for contentType: {} | contentId: {} | environment: {} | tenant: {}",
        contentType,
        contentId,
        environment,
        tenant);

    RecommenderRequest.RecommenderRequestBuilder builder = RecommenderRequest.builder().locale(EN);

    Response<RecommenderServiceResponse> response;

    if (PRODUCT_PAGE_CONTENT_TYPE.equals(contentType)) {
      builder.itemId(contentId);
      response =
          recommenderClient
              .deleteProductPageEntryFromRecommender(builder.build(), tenant)
              .execute();

    } else if (CATEGORY_PAGE_CONTENT_TYPE.equals(contentType)) {
      builder.categoryId(contentId);
      response =
          recommenderClient
              .deleteCategoryPageEntryFromRecommender(builder.build(), tenant)
              .execute();
    } else {
      return RecommenderServiceResponse.builder()
          .message("Unsupported content type: " + contentType)
          .build();
    }

    retrofitResponseCodeHandler.throwErrorIfResponseNotOk(
        response,
        RECOMMENDER_SERVICE,
        "Failed to delete " + contentType + " entry from recommender by entry id " + contentId);
    return response.body();
  }

  @SneakyThrows
  public void syncAllPages(String tenant, String environment) {
    log.info(
        "Starting full sync of product and category pages | environment: {} | tenant: {}",
        environment,
        tenant);

    List<String> allProductPageIds = contentfulService.fetchAllProductPageIds(tenant);
    bulkSyncProductPagesToRecommender(allProductPageIds, tenant);

    List<String> allCategoryPageIds = contentfulService.fetchAllCategoryPageIds(tenant);
    bulkSyncCategoryPagesToRecommender(allCategoryPageIds, tenant);

    log.info("Full sync completed | tenant: {} | environment: {}", tenant, environment);
  }

  @SneakyThrows
  private void bulkSyncProductPagesToRecommender(List<String> productPageIds, String tenant) {
    log.info("Processing bulk sync for ProductPage entries: {}", productPageIds.size());

    List<BulkSyncProductRecommenderRequest.Item> itemList = new ArrayList<>();

    for (String productPageId : productPageIds) {
      JSONObject pageData =
          resolvePageData(
              productPageId, PRODUCT_PAGE_CONTENT_TYPE, tenant, PRODUCT_PAGE_RESPONSE_KEY);
      if (pageData == null) continue;

      if (shouldSendPageToRecommender(pageData)) {
        if (pageData.optJSONObject(SEARCHABLE_CONTENT) == null) {
          log.warn(
              "Skipping ProductPage with missing searchable content | productPageId: {}",
              productPageId);
          continue;
        }
        itemList.add(
            BulkSyncProductRecommenderRequest.Item.builder()
                .locale(EN)
                .itemId(productPageId)
                .calloutBadge(buildCalloutBadge(pageData))
                .build());
      }
    }

    BulkSyncProductRecommenderRequest bulkRequest =
        BulkSyncProductRecommenderRequest.builder().items(itemList).build();

    log.info("Posting {} ProductPage items to recommender service", itemList.size());

    Response<RecommenderServiceResponse> response =
        recommenderClient.bulkSyncProductPagesToRecommender(bulkRequest, tenant).execute();

    retrofitResponseCodeHandler.throwErrorIfResponseNotOk(
        response, RECOMMENDER_SERVICE, "Failed to bulk sync product pages to recommender");
  }

  @SneakyThrows
  private void bulkSyncCategoryPagesToRecommender(List<String> categoryPageIds, String tenant) {
    log.info("Processing bulk sync for CategoryPage entries: {}", categoryPageIds.size());

    List<BulkSyncCategoryRecommenderRequest.Category> categoryList = new ArrayList<>();

    for (String categoryPageId : categoryPageIds) {
      JSONObject pageData =
          resolvePageData(
              categoryPageId, CATEGORY_PAGE_CONTENT_TYPE, tenant, CATEGORY_PAGE_RESPONSE_KEY);
      if (pageData == null) continue;

      if (shouldSendPageToRecommender(pageData)) {
        if (pageData.optJSONObject(SEARCHABLE_CONTENT) == null) {
          log.warn(
              "Skipping CategoryPage with missing searchable content | categoryPageId: {}",
              categoryPageId);
          continue;
        }
        categoryList.add(
            BulkSyncCategoryRecommenderRequest.Category.builder()
                .locale(EN)
                .categoryId(categoryPageId)
                .calloutBadge(buildCalloutBadge(pageData))
                .build());
      }
    }

    BulkSyncCategoryRecommenderRequest bulkRequest =
        BulkSyncCategoryRecommenderRequest.builder().categories(categoryList).build();

    log.info("Posting {} CategoryPage items to recommender service", categoryList.size());

    Response<RecommenderServiceResponse> response =
        recommenderClient.bulkSyncCategoryPagesToRecommender(bulkRequest, tenant).execute();

    retrofitResponseCodeHandler.throwErrorIfResponseNotOk(
        response, RECOMMENDER_SERVICE, "Failed to bulk sync category pages to recommender");
  }

  @SneakyThrows
  private JSONObject resolvePageData(
      String contentId, String contentType, String tenant, String responseKey) {
    JSONObject contentfulEntry =
        contentfulService.queryEntryByContentType(contentId, contentType, tenant);
    if (contentfulEntry == null
        || !contentfulEntry.has(DATA)
        || contentfulEntry.get(DATA) == null) {
      log.warn("Skipping invalid Contentful entry for contentId: {}", contentId);
      return null;
    }
    JSONObject pageData = contentfulEntry.getJSONObject(DATA).optJSONObject(responseKey);
    if (pageData == null) {
      log.warn("{} data is unavailable for objectId: {}", contentType, contentId);
    }
    return pageData;
  }

  private CalloutBadge buildCalloutBadge(JSONObject pageData) {
    JSONObject sc = pageData.optJSONObject(SEARCHABLE_CONTENT);
    if (sc == null) return null;
    JSONObject callout = sc.optJSONObject(CALLOUT);
    if (callout == null) return null;
    JSONArray items = callout.optJSONArray(ITEMS);
    if (items == null || items.isEmpty()) return null;
    JSONObject firstItem = items.optJSONObject(0);
    if (firstItem == null) return null;
    return CalloutBadge.builder()
        .name(firstItem.optString(NAME))
        .badgeText(firstItem.optString(BADGE_TEXT))
        .badgeColorVariant(firstItem.optString(BADGE_COLOUR_VARIANT))
        .badgePromotionStartDate(firstItem.optString(BADGE_PROMOTION_START_DATE))
        .badgePromotionEndDate(firstItem.optString(BADGE_PROMOTION_END_DATE))
        .build();
  }

  private boolean shouldSendPageToRecommender(JSONObject pageData) {

    // 1. Check displayName
    String displayName = pageData.optString(DISPLAY_NAME, "").toLowerCase();

    if (displayName.contains(TEST)
        || displayName.contains(DUMMY)
        || displayName.contains(REVIEW)
        || displayName.contains(DEMO)) {
      return false;
    }

    // 2. Check tags
    JSONObject metadata = pageData.optJSONObject(CONTENTFUL_METADATA);
    if (metadata == null) return true; // no tags → allow

    JSONArray tags = metadata.optJSONArray(TAGS);
    if (tags == null || tags.isEmpty()) return true; // no tags → allow

    for (int i = 0; i < tags.length(); i++) {
      JSONObject tag = tags.getJSONObject(i);
      String tagId = tag.optString(ID);

      if (TEST.equalsIgnoreCase(tagId)) {
        return false; // block if tag = test
      }
    }

    return true;
  }
}
