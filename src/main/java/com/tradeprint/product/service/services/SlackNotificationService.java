package com.tradeprint.product.service.services;

import com.tradeprint.product.service.clients.retrofit.SlackApiClient;
import com.tradeprint.product.service.exceptions.BusinessException;
import com.tradeprint.product.service.exceptions.Details;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import retrofit2.Response;

@Service
@Slf4j
@RequiredArgsConstructor
public class SlackNotificationService {

  @Value("${slack.webhook-url}")
  private String slackWebhookUrl;

  private final SlackApiClient slackApiClient;

  /**
   * Sends a generic Slack message.
   *
   * @param slackMessage the message to send.
   */
  public void sendNotification(String slackMessage) {
    Map<String, Object> payload = new HashMap<>();
    payload.put("text", slackMessage);

    try {
      Response<Void> response = slackApiClient.postMessage(slackWebhookUrl, payload).execute();
      if (!response.isSuccessful() && response.errorBody() != null) {
        String error;
        try {
          error = response.errorBody().string();
        } finally {
          response.errorBody().close();
        }
        log.error("Failed to send Slack message. Code: {}, Error: {}", response.code(), error);
      }
    } catch (IOException e) {
      log.error("Error occurred while sending slack message: {} ", e.getMessage());
    }
  }

  public void sendIndexQueueFailureNotification(
      String tenant, String contentType, String objectId, String environment, Exception ex) {

    String process = "Product Microservice : Indexing Queue";
    String errorMessage = ex.getMessage() != null ? ex.getMessage() : "Unknown Error";

    String payload =
        """
            ```%s
            Tenant: %s
            Content Type: %s
            Object Id: %s
            Environment: %s
            Timestamp: %s

            *Failed while queueing indexing task : Exception: %s*
            ```"""
            .formatted(
                process,
                tenant,
                contentType,
                objectId,
                environment,
                LocalDateTime.now(),
                errorMessage);

    sendNotification(payload);
  }

  public void sendLegacySyncFailureNotification(
      String tenant, String productKey, String action, String correlationId, Exception ex) {
    String process = "Product Microservice : Legacy Sync";
    String serviceName = "";
    List<String> errorMessages = new ArrayList<>();

    if (ex instanceof BusinessException bx && bx.getDetails() != null) {
      Details detailsObj = bx.getDetails();
      serviceName = detailsObj.getServiceName();
      if (detailsObj.getErrors() != null) {
        errorMessages = detailsObj.getErrors();
      }
    }

    StringBuilder formattedDetails = new StringBuilder();
    if (!serviceName.isEmpty() || !errorMessages.isEmpty()) {
      formattedDetails.append("Service Name: ").append(serviceName).append("\n");
      if (!errorMessages.isEmpty()) {
        formattedDetails.append("Errors:\n");
        for (String error : errorMessages) {
          formattedDetails.append("  - ").append(error).append("\n");
        }
      }
    }

    String payload =
        """
                      ```%s
                      Product Key: %s
                      Action: %s
                      Tenant: %s
                      Correlation Id: %s
                      Timestamp: %s

                      *Failed to sync product in contentful : Exception: %s*
                      %s
                      ```"""
            .formatted(
                process,
                productKey,
                action,
                tenant,
                correlationId,
                LocalDateTime.now(),
                ex.getMessage(),
                formattedDetails.toString().trim());
    sendNotification(payload);
  }
}
