package com.tradeprint.product.service.services.contentful;

import static com.tradeprint.product.service.constant.ServiceNames.CONTENTFUL_RETRY_SERVICE;

import com.contentful.java.cma.model.CMAEntry;
import com.contentful.java.cma.model.CMAHttpException;
import com.tradeprint.product.service.constant.RetryConstants;
import com.tradeprint.product.service.enums.RetryDecision;
import com.tradeprint.product.service.exceptions.BusinessException;
import com.tradeprint.product.service.exceptions.ErrorCode;
import com.tradeprint.product.service.exceptions.RetrofitResponseCodeHandler;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import okhttp3.ResponseBody;
import org.springframework.stereotype.Service;
import retrofit2.Response;

@Slf4j
@Service
@RequiredArgsConstructor
public class ContentfulRetryService {
  private final RetrofitResponseCodeHandler responseCodeHandler;

  /** Execute operation with retry logic */
  public <T> T executeWithRetry(Supplier<T> operation, String description) {
    return executeWithRetry(operation, description, null, false);
  }

  /** Execute operation with retry logic and conflict handling */
  public <T> T executeWithRetry(
      Supplier<T> operation, String description, Supplier<T> onConflict, boolean swallowNotFound) {

    Exception lastException = null;
    long delay = RetryConstants.INITIAL_DELAY_MS;

    for (int attempt = 1; attempt <= RetryConstants.MAX_RETRY_ATTEMPTS; attempt++) {
      try {
        T result = operation.get();
        if (attempt > 1) {
          log.info("Successfully completed after {} attempts: {}", attempt, description);
        }
        return result;

      } catch (CMAHttpException e) {
        lastException = e;
        RetryDecision decision = shouldRetry(e, attempt, description);

        if (decision == RetryDecision.HANDLE_404 && swallowNotFound && onConflict != null) {
          log.info("404 Not Found - treating as success: {}", description);
          return onConflict.get();
        }

        if (decision == RetryDecision.HANDLE_CONFLICT && onConflict != null) {
          log.warn(
              "Conflict detected (attempt {}), resolving immediately: {}", attempt, description);
          return onConflict.get();
        }

        if (decision == RetryDecision.RETRY_WITH_DELAY) {
          delay = applyBackoffAndSleep(attempt, description, delay, e);
        } else {
          log.error(
              "Final attempt {} failed: {} - Error: {}", attempt, description, e.getMessage());
          break;
        }

      } catch (Exception e) {
        log.error("Unexpected exception during {}: {}", description, e.getMessage(), e);
        throw new RuntimeException("Unexpected error during " + description, e);
      }
    }

    handleFinalException(lastException, description);
    return null; // Never reached
  }

  /** Execute operation with conflict resolution for CMA entries */
  public <T extends CMAEntry> T executeWithConflictResolution(
      Supplier<T> operation, Supplier<T> fetchLatest, T originalEntry, String description) {

    Exception lastException = null;
    long delay = RetryConstants.INITIAL_DELAY_MS;

    for (int attempt = 1; attempt <= RetryConstants.MAX_RETRY_ATTEMPTS; attempt++) {
      try {
        T result = operation.get();
        if (attempt > 1) {
          log.info("Successfully completed after {} attempts: {}", attempt, description);
        }
        return result;

      } catch (CMAHttpException e) {
        lastException = e;

        if (e.responseCode() == 409) {
          log.warn("Version conflict detected (attempt {}), resolving: {}", attempt, description);
          try {
            T latestEntry = fetchLatest.get();
            originalEntry.setVersion(latestEntry.getVersion());
            String updatedDescription =
                updateDescriptionWithVersion(description, latestEntry.getVersion());
            log.info(
                "Successfully resolved conflict with version {}: {}",
                latestEntry.getVersion(),
                updatedDescription);
            continue;

          } catch (Exception fetchException) {
            log.error(
                "Failed to resolve version conflict: {} - Error: {}",
                description,
                fetchException.getMessage());
            handleFinalException(e, description);
          }
        }

        RetryDecision decision = shouldRetry(e, attempt, description);
        if (decision == RetryDecision.RETRY_WITH_DELAY) {
          delay = applyBackoffAndSleep(attempt, description, delay, e);
        } else {
          log.error(
              "Final attempt {} failed: {} - Error: {}", attempt, description, e.getMessage());
          break;
        }

      } catch (Exception e) {
        log.error("Unexpected exception: {} - Error: {}", description, e.getMessage());
        throw new RuntimeException("Unexpected error during " + description, e);
      }
    }

    handleFinalException(lastException, description);
    return null; // Never reached
  }

  /** Execute void operation with retry logic */
  public void executeWithRetryVoid(Runnable operation, String description, Runnable onNotFound) {
    executeWithRetry(
        () -> {
          operation.run();
          return null;
        },
        description,
        onNotFound != null
            ? () -> {
              onNotFound.run();
              return null;
            }
            : null,
        true);
  }

  private long applyBackoffAndSleep(
      int attempt, String description, long currentDelay, CMAHttpException e) {

    log.warn(
        "Attempt {} failed, retrying in {}ms: {} - Error: {}",
        attempt,
        currentDelay,
        description,
        e.getMessage());
    try {
      Thread.sleep(currentDelay);
      return Math.min(
          (long) (currentDelay * RetryConstants.BACKOFF_MULTIPLIER), RetryConstants.MAX_DELAY_MS);
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
      throw new BusinessException(
          ErrorCode.SERVER_ERROR, "Interrupted during retry delay: " + ex.getMessage());
    }
  }

  private String updateDescriptionWithVersion(String description, Integer newVersion) {
    if (description.contains(" v")) {
      return description.replaceAll(" v\\d+", " v" + newVersion);
    } else {
      int tenantIndex = description.indexOf(" for tenant[");
      if (tenantIndex > 0) {
        return description.substring(0, tenantIndex)
            + " v"
            + newVersion
            + description.substring(tenantIndex);
      }
    }
    return description;
  }

  private RetryDecision shouldRetry(CMAHttpException exception, int attempt, String description) {
    if (attempt >= RetryConstants.MAX_RETRY_ATTEMPTS) {
      return RetryDecision.FAIL;
    }

    int statusCode = exception.responseCode();

    if (statusCode == 404) {
      return RetryDecision.HANDLE_404;
    }

    if (statusCode == 409) {
      log.debug("Conflict detected for: {}", description);
      return RetryDecision.HANDLE_CONFLICT;
    }

    if (statusCode == 429) {
      log.debug("Rate limit detected for: {}", description);
      return RetryDecision.RETRY_WITH_DELAY;
    }

    if (statusCode >= 500 && statusCode < 600) {
      log.debug("Server error {} detected for: {}", statusCode, description);
      return RetryDecision.RETRY_WITH_DELAY;
    }

    return RetryDecision.FAIL;
  }

  private void handleFinalException(Exception exception, String description) {
    log.error(
        "Failed after {} attempts: {} - Final error: {}",
        RetryConstants.MAX_RETRY_ATTEMPTS,
        description,
        exception.getMessage());

    if (exception instanceof BusinessException be) {
      throw be;
    }

    if (exception instanceof CMAHttpException cx) {
      handleCMAHttpException(cx, String.format("Unable to %s after retries", description));
    } else {
      throw new BusinessException(ErrorCode.SERVER_ERROR, exception.getMessage());
    }
  }

  private void handleCMAHttpException(CMAHttpException cmaException, String customMessage) {
    try {
      String errorBody =
          cmaException.getErrorBody() != null ? cmaException.getErrorBody().toString() : "";
      Response<?> mockResponse =
          Response.error(
              cmaException.responseCode(),
              ResponseBody.create(okhttp3.MediaType.parse("application/json"), errorBody));

      responseCodeHandler.throwErrorIfResponseNotOk(
          mockResponse, CONTENTFUL_RETRY_SERVICE, customMessage);
    } catch (BusinessException be) {
      throw be;
    } catch (Exception e) {
      log.error("Error handling CMAHttpException: {}", e.getMessage());
      String detailedMessage =
          String.format(
              "%s - HTTP %d: %s",
              customMessage,
              cmaException.responseCode(),
              cmaException.responseMessage() != null
                  ? cmaException.responseMessage()
                  : cmaException.getMessage());
      throw new BusinessException(ErrorCode.SERVER_ERROR, detailedMessage);
    }
  }
}
