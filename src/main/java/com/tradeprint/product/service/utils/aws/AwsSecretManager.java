package com.tradeprint.product.service.utils.aws;

import java.util.Map;
import org.springframework.boot.json.JsonParser;
import org.springframework.boot.json.JsonParserFactory;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.secretsmanager.SecretsManagerClient;
import software.amazon.awssdk.services.secretsmanager.model.GetSecretValueRequest;
import software.amazon.awssdk.services.secretsmanager.model.GetSecretValueResponse;

/** Utility class for accessing secrets stored in AWS Secrets Manager. */
@Component
public class AwsSecretManager {

  /**
   * Retrieves the secret from AWS Secrets Manager.
   *
   * @param secretName name of the secret to retrieve.
   * @return secret value as a string.
   */
  public String getSecrets(String secretName) {
    SecretsManagerClient secretsClient =
        SecretsManagerClient.builder().region(Region.EU_WEST_2).build();

    GetSecretValueRequest valueRequest =
        GetSecretValueRequest.builder().secretId(secretName).build();

    GetSecretValueResponse valueResponse = secretsClient.getSecretValue(valueRequest);
    return valueResponse.secretString();
  }

  /**
   * Retrieves a specific secret value From Secret identified by the key.
   *
   * @param secretName name of the secret to retrieve
   * @param key The key identifying the specific secret value within the retrieved Secret JSON
   * @return The secret value associated with the key.
   * @throws RuntimeException If there is an issue parsing the JSON or accessing the secret.
   */
  public String getSecretValue(String secretName, String key) {
    String secret = getSecrets(secretName);
    JsonParser parser = JsonParserFactory.getJsonParser();
    Map<String, Object> secretMap = parser.parseMap(secret);

    if (!secretMap.containsKey(key)) {
      return null;
    }

    return secretMap.get(key).toString();
  }
}
