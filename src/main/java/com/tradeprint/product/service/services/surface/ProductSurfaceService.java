package com.tradeprint.product.service.services.surface;

import static com.tradeprint.product.service.constant.ServiceNames.CIMPRESS_PRODUCT_SERVICE;
import static com.tradeprint.product.service.exceptions.ErrorCode.SERVER_ERROR;

import com.fasterxml.jackson.databind.JsonNode;
import com.tradeprint.product.service.clients.retrofit.CimpressResourceClient;
import com.tradeprint.product.service.exceptions.BusinessException;
import com.tradeprint.product.service.exceptions.RetrofitResponseCodeHandler;
import com.tradeprint.product.service.services.BackboneService;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import retrofit2.Response;

/**
 * Resolves the calculated surface set for a product selection via a three-hop chain: backbone's
 * configUrl endpoint returns a validation URI, the validation resource links to the calculated
 * surface set, and the first linked surface set is returned verbatim.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductSurfaceService {

  private static final String VALIDATION_URI = "validationUri";
  private static final String RELATED_RESOURCES = "relatedResources";
  private static final String CALCULATED_SURFACE_SET = "calculatedSurfaceSet";
  private static final String HREF = "href";

  private final BackboneService backboneService;
  private final CimpressResourceClient cimpressResourceClient;
  private final RetrofitResponseCodeHandler retrofitResponseCodeHandler;

  public JsonNode getCalculatedSurfaceSet(
      String productIdOrKey, JsonNode selection, String tenant) {
    JsonNode configResponse =
        backboneService.getProductConfigUrl(productIdOrKey, selection, tenant);

    String validationUri = configResponse.path(VALIDATION_URI).asText(null);
    if (validationUri == null || validationUri.isBlank()) {
      throw new BusinessException(
          SERVER_ERROR,
          "No validationUri returned by backbone configUrl for product " + productIdOrKey);
    }

    JsonNode validationResponse =
        fetchCimpressResource(validationUri, "validation resource", productIdOrKey);

    JsonNode surfaceSets = validationResponse.path(RELATED_RESOURCES).path(CALCULATED_SURFACE_SET);
    if (!surfaceSets.isArray() || surfaceSets.isEmpty()) {
      throw new BusinessException(
          SERVER_ERROR,
          "No calculatedSurfaceSet returned by validation resource for product " + productIdOrKey);
    }

    // Only the first surface set is ever used, even when the array has more entries.
    String surfaceSetUrl = surfaceSets.get(0).path(HREF).asText(null);
    if (surfaceSetUrl == null || surfaceSetUrl.isBlank()) {
      throw new BusinessException(
          SERVER_ERROR,
          "calculatedSurfaceSet entry has no href in validation resource for product "
              + productIdOrKey);
    }

    return fetchCimpressResource(surfaceSetUrl, "calculated surface set", productIdOrKey);
  }

  @SneakyThrows
  private JsonNode fetchCimpressResource(String url, String resourceName, String productIdOrKey) {
    Response<JsonNode> response = cimpressResourceClient.getResource(url).execute();
    retrofitResponseCodeHandler.throwErrorIfResponseNotOk(
        response,
        CIMPRESS_PRODUCT_SERVICE,
        "Failed to fetch " + resourceName + " for product " + productIdOrKey);
    return response.body();
  }
}
