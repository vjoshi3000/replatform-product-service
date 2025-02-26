package com.tradeprint.product.service.services;

import com.tradeprint.product.service.clients.retrofit.SlackApiClient;
import java.io.IOException;
import java.util.HashMap;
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
      if (!response.isSuccessful()) {
        log.error("Failed to send Slack message. Response code: " + response.code());
      }
    } catch (IOException e) {
      log.error("Error occurred while sending slack message: {} ", e.getMessage());
    }
  }
}
