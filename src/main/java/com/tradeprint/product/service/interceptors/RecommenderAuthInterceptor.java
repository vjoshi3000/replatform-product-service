package com.tradeprint.product.service.interceptors;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.tradeprint.product.service.clients.retrofit.CimpressOauthClient;
import com.tradeprint.product.service.models.auth.CimpressAuthToken;
import com.tradeprint.product.service.models.config.TenantConfiguration;
import com.tradeprint.product.service.services.configuration.TenantConfigurationService;
import com.tradeprint.product.service.utils.aws.AwsSecretManager;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import okhttp3.HttpUrl;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RecommenderAuthInterceptor implements Interceptor {
  private static final String AUTHORIZATION = "Authorization";
  private final CimpressOauthClient cimpressOauthService;
  private final ObjectMapper objectMapper;
  private final TenantConfigurationService tenantConfigurationService;
  private final AwsSecretManager awsSecretManager;

  @Value("${cimpress.oauth.audience}")
  private String audience;

  @Value("${cimpress.oauth.grant_type}")
  private String grantType;

  @Value("${recommender-service.lob}")
  private String lob;

  @Value("${recommender-service.tenant}")
  private String recommenderTenant;

  private String cimpressAccessAuthToken = null;

  @Override
  public Response intercept(Chain chain) throws IOException {
    Request request = chain.request();
    String tenant = request.header("x-tenant");

    if (null == cimpressAccessAuthToken) {
      getNewOAuthToken();
    }

    TenantConfiguration tenantConfiguration =
        tenantConfigurationService.getTenantConfiguration(tenant);

    if (tenant != null) {
      // Logic to determine new base URL
      String newBaseUrl = tenantConfiguration.getRecommenderBaseUrl();
      HttpUrl newUrl =
          Objects.requireNonNull(HttpUrl.parse(newBaseUrl))
              .newBuilder()
              .encodedPath(request.url().encodedPath()) // Keep the original endpoint path
              .query(request.url().query()) // Keep the query params
              .build();

      request = request.newBuilder().url(newUrl).build();
    }

    Request newRequest =
        request
            .newBuilder()
            .addHeader(AUTHORIZATION, "Bearer " + cimpressAccessAuthToken)
            .addHeader("Tenant", recommenderTenant)
            .addHeader("lob", lob)
            .build();

    Response response = chain.proceed(newRequest);

    boolean unauthorized =
        response.code() == HttpURLConnection.HTTP_UNAUTHORIZED
            || response.code() == HttpURLConnection.HTTP_FORBIDDEN;

    if (unauthorized) {
      response.close();
      getNewOAuthToken();
      Request modifiedRequest =
          request
              .newBuilder()
              .addHeader(AUTHORIZATION, "Bearer " + cimpressAccessAuthToken)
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
    authTokenRequest.put("audience", audience);
    authTokenRequest.put("grant_type", grantType);
    authTokenRequest.put("client_id", awsSecretManager.getSecretValue("cimpress", "clientId"));
    authTokenRequest.put(
        "client_secret", awsSecretManager.getSecretValue("cimpress", "clientSecret"));

    return authTokenRequest;
  }
}
