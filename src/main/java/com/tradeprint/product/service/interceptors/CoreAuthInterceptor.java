package com.tradeprint.product.service.interceptors;

import static com.tradeprint.product.service.constant.AuthConstant.AUDIENCE;
import static com.tradeprint.product.service.constant.AuthConstant.AUTHORIZATION;
import static com.tradeprint.product.service.constant.AuthConstant.AUTHORIZATION_BEARER_PREFIX;
import static com.tradeprint.product.service.constant.AuthConstant.CLIENT_ID;
import static com.tradeprint.product.service.constant.AuthConstant.CLIENT_ID_SECRET_KEY;
import static com.tradeprint.product.service.constant.AuthConstant.CLIENT_SECRET;
import static com.tradeprint.product.service.constant.AuthConstant.CLIENT_SECRET_SECRET_KEY;
import static com.tradeprint.product.service.constant.AuthConstant.GRANT_TYPE;
import static com.tradeprint.product.service.constant.CommonConstant.CIMPRESS;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.tradeprint.product.service.clients.retrofit.CimpressOauthClient;
import com.tradeprint.product.service.models.auth.CimpressAuthToken;
import com.tradeprint.product.service.utils.aws.AwsSecretManager;
import java.io.IOException;
import java.net.HttpURLConnection;
import lombok.RequiredArgsConstructor;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Interceptor for adding Cimpress authorization headers to outgoing requests. It retrieves the
 * Cimpress token from in memory cache and adds it as a header to the request.
 */
@Service
@RequiredArgsConstructor
public class CoreAuthInterceptor implements Interceptor {
  private final CimpressOauthClient cimpressOauthService;
  private final ObjectMapper objectMapper;
  private final AwsSecretManager awsSecretManager;

  @Value("${cimpress.oauth.audience}")
  private String audience;

  @Value("${cimpress.oauth.grant_type}")
  private String grantType;

  private String cimpressAccessAuthToken = null;

  @NotNull
  @Override
  public Response intercept(Chain chain) throws IOException {

    Request request = chain.request();

    if (null == cimpressAccessAuthToken) {
      getNewOAuthToken();
    }

    Request newRequest =
        request
            .newBuilder()
            .addHeader(AUTHORIZATION, AUTHORIZATION_BEARER_PREFIX + cimpressAccessAuthToken)
            .build();

    Response response = chain.proceed(newRequest);

    boolean unauthorized =
        response.code() == HttpURLConnection.HTTP_UNAUTHORIZED
            || response.code() == HttpURLConnection.HTTP_FORBIDDEN;
    if (unauthorized) {
      getNewOAuthToken();
      Request modifiedRequest =
          request
              .newBuilder()
              .addHeader(AUTHORIZATION, AUTHORIZATION_BEARER_PREFIX + cimpressAccessAuthToken)
              .build();
      response = chain.proceed(modifiedRequest);
    }

    return response;
  }

  public void getNewOAuthToken() throws IOException {
    CimpressAuthToken response =
        cimpressOauthService.getCimpressAuthToken(createOAuthTokenRequest()).execute().body();
    cimpressAccessAuthToken = response.getAccessToken();
  }

  private JsonNode createOAuthTokenRequest() {
    ObjectNode authTokenRequest = objectMapper.createObjectNode();
    authTokenRequest.put(AUDIENCE, audience);
    authTokenRequest.put(GRANT_TYPE, grantType);
    authTokenRequest.put(
        CLIENT_ID, awsSecretManager.getSecretValue(CIMPRESS, CLIENT_ID_SECRET_KEY));
    authTokenRequest.put(
        CLIENT_SECRET, awsSecretManager.getSecretValue(CIMPRESS, CLIENT_SECRET_SECRET_KEY));

    return authTokenRequest;
  }
}
