package com.tradeprint.product.service.services.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.tradeprint.product.service.clients.retrofit.CoreServiceAuthClient;
import com.tradeprint.product.service.constant.AuthConstant;
import com.tradeprint.product.service.models.auth.CoreServiceLoginResponse;
import com.tradeprint.product.service.utils.aws.AwsSecretManager;
import java.io.IOException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import retrofit2.Response;

/**
 * Service that authenticates against the core-service {@code /login} endpoint and returns the login
 * response containing the access token. Credentials are read from AWS Secrets Manager and a fresh
 * login is performed on every call.
 */
@Slf4j
@Service
public class CoreServiceAuthService {

  private static final String USERNAME_KEY = "username";
  private static final String PASSWORD_KEY = "password";

  private final CoreServiceAuthClient coreServiceAuthClient;
  private final AwsSecretManager awsSecretManager;
  private final ObjectMapper objectMapper;

  @Value("${aws.secret-manager.core-service-auth-secret}")
  private String coreServiceAuthSecret;

  public CoreServiceAuthService(
      CoreServiceAuthClient coreServiceAuthClient,
      AwsSecretManager awsSecretManager,
      ObjectMapper objectMapper) {
    this.coreServiceAuthClient = coreServiceAuthClient;
    this.awsSecretManager = awsSecretManager;
    this.objectMapper = objectMapper;
  }

  /**
   * Logs into the core-service and returns the full login response.
   *
   * @return the core-service login response including the token and expiry metadata.
   * @throws IOException if the call to the core-service fails or returns a non-successful status.
   */
  public CoreServiceLoginResponse login() throws IOException {
    String username = awsSecretManager.getSecretValue(coreServiceAuthSecret, USERNAME_KEY);
    String password = awsSecretManager.getSecretValue(coreServiceAuthSecret, PASSWORD_KEY);

    ObjectNode loginRequest = objectMapper.createObjectNode();
    loginRequest.put(USERNAME_KEY, username);
    loginRequest.put(PASSWORD_KEY, password);

    Response<CoreServiceLoginResponse> response =
        coreServiceAuthClient.login(loginRequest).execute();

    if (response.isSuccessful() && response.body() != null) {
      CoreServiceLoginResponse loginResponse = response.body();
      loginResponse.setBaseUrl(AuthConstant.CORE_SERVICE_BASE_URL);
      return loginResponse;
    }

    String errorMsg =
        response.errorBody() != null ? response.errorBody().string() : "unknown error";
    throw new IOException(
        "Failed to fetch core-service token: HTTP " + response.code() + ", error: " + errorMsg);
  }
}
