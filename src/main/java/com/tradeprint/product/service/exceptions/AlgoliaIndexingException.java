package com.tradeprint.product.service.exceptions;

import static com.tradeprint.product.service.enums.ServiceNames.ALGOLIA_INDEXING_SERVICE;

import java.util.List;

public class AlgoliaIndexingException extends BusinessException {

  private AlgoliaIndexingException(ErrorCode errorCode, String message) {
    super(errorCode, message);
  }

  private AlgoliaIndexingException(ErrorCode errorCode, String message, Details details) {
    super(errorCode, message, details);
  }

  public static AlgoliaIndexingException clientNotFound(String tenant) {
    return new AlgoliaIndexingException(
        ErrorCode.SERVER_ERROR,
        String.format("Algolia client is not available for tenant '%s'.", tenant));
  }

  public static AlgoliaIndexingException objectDeletionFailed(String objectId, String tenant) {
    return new AlgoliaIndexingException(
        ErrorCode.SERVER_ERROR,
        String.format(
            "Failed to delete object '%s' from Algolia for tenant '%s'.", objectId, tenant));
  }

  public static AlgoliaIndexingException objectAdditionFailed(String objectId, String tenant) {
    return new AlgoliaIndexingException(
        ErrorCode.SERVER_ERROR,
        String.format("Failed to add object '%s' from Algolia for tenant '%s'.", objectId, tenant));
  }

  public static AlgoliaIndexingException unexpectedError(String tenant, String errorMessage) {
    return new AlgoliaIndexingException(
        ErrorCode.SERVER_ERROR,
        String.format("Unexpected error occurred"),
        buildDetails(tenant, errorMessage));
  }

  private static Details buildDetails(String tenant, String errorMessage) {
    return new Details(
        ALGOLIA_INDEXING_SERVICE.getServiceName(),
        List.of(String.format("Error encountered for tenant '%s': %s", tenant, errorMessage)));
  }
}
