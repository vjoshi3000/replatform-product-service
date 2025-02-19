package com.tradeprint.product.service.services.contentful;

import static com.tradeprint.product.service.enums.ServiceNames.CONTENTFUL_SERVICE;

import com.tradeprint.product.service.clients.retrofit.ContentfulGraphqlClient;
import com.tradeprint.product.service.exceptions.RetrofitResponseCodeHandler;
import com.tradeprint.product.service.models.config.TenantConfiguration;
import com.tradeprint.product.service.services.configuration.TenantConfigurationService;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import okhttp3.ResponseBody;
import org.json.JSONObject;
import org.springframework.stereotype.Service;
import retrofit2.Response;

@Service
@Slf4j
@RequiredArgsConstructor
public class ContentfulService {

  private final ContentfulGraphqlClient contentfulGraphqlClient;
  private final TenantConfigurationService configurationService;
  private final RetrofitResponseCodeHandler responseCodeHandler;

  public JSONObject fetchEntry(String entryId, String tenant) {
    try {
      TenantConfiguration config = configurationService.getTenantConfiguration(tenant);

      String contentfulApiKey = config.getContentfulApiKey();
      String contentfulSpaceId = config.getContentfulSpaceId();
      String contentfulEnvironment = config.getContentfulEnvironment();
      String query = buildGraphQLQuery(entryId);

      Response<ResponseBody> response =
          contentfulGraphqlClient
              .fetchEntry(
                  contentfulSpaceId, contentfulEnvironment, "Bearer " + contentfulApiKey, query)
              .execute();
      responseCodeHandler.throwErrorIfResponseNotOk(
          response, CONTENTFUL_SERVICE.serviceName, "Failed to fetch Contentful entry");
      String jsonString = response.body().string();
      return new JSONObject(jsonString);
    } catch (IOException e) {
      log.error("Error fetching entry from Contentful for entryId: {}", entryId, e);
      throw new RuntimeException("Failed to fetch Contentful entry", e);
    }
  }

  private String buildGraphQLQuery(String entryId) {
    return "query { ProductPage: productPage(id: \""
        + entryId
        + "\", locale: \"en-GB\") { "
        + "displayName: name "
        + "path: alias "
        + "image: searchableImage { url } "
        + "product { productKey } "
        + "seo { seoRobots seoDescription } "
        + "description: searchableDescription { json } "
        + "callout: calloutBadgesCollection(limit: 1) { "
        + "items { name badgeText badgePromotionStartDate badgePromotionEndDate badgeColorVariant } "
        + "} "
        + "} "
        + "}";
  }
}
