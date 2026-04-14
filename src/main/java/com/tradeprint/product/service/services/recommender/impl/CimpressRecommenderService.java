package com.tradeprint.product.service.services.recommender.impl;

import static com.tradeprint.product.service.constant.ContentfulConstant.BADGE_COLOUR_VARIANT;
import static com.tradeprint.product.service.constant.ContentfulConstant.BADGE_PROMOTION_END_DATE;
import static com.tradeprint.product.service.constant.ContentfulConstant.BADGE_PROMOTION_START_DATE;
import static com.tradeprint.product.service.constant.ContentfulConstant.BADGE_TEXT;
import static com.tradeprint.product.service.constant.ContentfulConstant.CALLOUT;
import static com.tradeprint.product.service.constant.ContentfulConstant.CATEGORY_PAGE_CONTENT_TYPE;
import static com.tradeprint.product.service.constant.ContentfulConstant.CATEGORY_PAGE_RESPONSE_KEY;
import static com.tradeprint.product.service.constant.ContentfulConstant.NAME;
import static com.tradeprint.product.service.constant.ContentfulConstant.PRODUCT_PAGE_CONTENT_TYPE;
import static com.tradeprint.product.service.constant.ContentfulConstant.PRODUCT_PAGE_RESPONSE_KEY;
import static com.tradeprint.product.service.constant.ContentfulConstant.PUBLISHED;
import static com.tradeprint.product.service.constant.ContentfulConstant.SEARCHABLE_CONTENT;
import static com.tradeprint.product.service.constant.ProductConstant.EN;
import static com.tradeprint.product.service.constant.ServiceNames.BACKBONE_SERVICE;
import static com.tradeprint.product.service.constant.SitemapConstant.DATA;
import static com.tradeprint.product.service.constant.SitemapConstant.ITEMS;

import com.tradeprint.product.service.clients.retrofit.RecommenderClient;
import com.tradeprint.product.service.exceptions.RetrofitResponseCodeHandler;
import com.tradeprint.product.service.models.recommender.cimpress.RecommenderRequest;
import com.tradeprint.product.service.models.recommender.cimpress.RecommenderRequest.CalloutBadge;
import com.tradeprint.product.service.models.recommender.request.AddRecommenderRequest;
import com.tradeprint.product.service.models.recommender.response.RecommenderServiceResponse;
import com.tradeprint.product.service.services.contentful.ContentfulService;
import com.tradeprint.product.service.services.recommender.RecommenderService;
import java.util.Objects;
import java.util.stream.Stream;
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

    JSONObject pageData =
        Stream.of(PRODUCT_PAGE_RESPONSE_KEY, CATEGORY_PAGE_RESPONSE_KEY)
            .map(data::optJSONObject)
            .filter(Objects::nonNull)
            .findFirst()
            .orElse(null);

    if (pageData == null) {
      throw new IllegalArgumentException(
          "Neither ProductPage nor CategoryPage data is available for objectId: "
              + request.getContentId());
    }

    CalloutBadge calloutBadge = null;
    JSONObject firstItem = null;

    JSONObject sc = pageData.optJSONObject(SEARCHABLE_CONTENT);
    if (sc != null) {
      JSONObject callout = sc.optJSONObject(CALLOUT);
      if (callout != null) {
        JSONArray items = callout.optJSONArray(ITEMS);
        if (items != null && !items.isEmpty()) {
          firstItem = items.getJSONObject(0);
        }
      }
    }

    if (firstItem != null) {
      calloutBadge =
          CalloutBadge.builder()
              .name(firstItem.optString(NAME))
              .badgeText(firstItem.optString(BADGE_TEXT))
              .badgeColorVariant(firstItem.optString(BADGE_COLOUR_VARIANT))
              .badgePromotionStartDate(firstItem.optString(BADGE_PROMOTION_START_DATE))
              .badgePromotionEndDate(firstItem.optString(BADGE_PROMOTION_END_DATE))
              .build();
    }

    // Build request
    RecommenderRequest.RecommenderRequestBuilder requestBuilder =
        RecommenderRequest.builder()
            .action(PUBLISHED)
            .locale(EN)
            .calloutBadge(calloutBadge); // safe even if null

    // Set ID
    switch (request.getContentType()) {
      case PRODUCT_PAGE_CONTENT_TYPE:
        requestBuilder.item_id(request.getContentId());
        break;
      case CATEGORY_PAGE_CONTENT_TYPE:
        requestBuilder.category_id(request.getContentId());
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
        BACKBONE_SERVICE,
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

    RecommenderRequest deleteRequest =
        RecommenderRequest.builder().item_id(contentId).locale(EN).build();

    Response<RecommenderServiceResponse> response;

    if (PRODUCT_PAGE_CONTENT_TYPE.equals(contentType)) {
      response =
          recommenderClient.deleteProductPageEntryFromRecommender(deleteRequest, tenant).execute();
    } else if (CATEGORY_PAGE_CONTENT_TYPE.equals(contentType)) {
      response =
          recommenderClient.deleteCategoryPageEntryFromRecommender(deleteRequest, tenant).execute();
    } else {
      return RecommenderServiceResponse.builder()
          .message("Unsupported content type: " + contentType)
          .build();
    }

    retrofitResponseCodeHandler.throwErrorIfResponseNotOk(
        response,
        BACKBONE_SERVICE,
        "Failed to delete " + contentType + " entry from recommender by entry id " + contentId);
    return response.body();
  }
}
