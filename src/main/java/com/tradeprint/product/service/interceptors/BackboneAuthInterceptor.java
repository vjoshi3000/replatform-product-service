package com.tradeprint.product.service.interceptors;

import static com.tradeprint.product.service.constant.AuthConstant.AUDIENCE;
import static com.tradeprint.product.service.constant.AuthConstant.AUTHORIZATION;
import static com.tradeprint.product.service.constant.AuthConstant.AUTHORIZATION_BEARER_PREFIX;
import static com.tradeprint.product.service.constant.AuthConstant.CLIENT_ID;
import static com.tradeprint.product.service.constant.AuthConstant.CLIENT_SECRET;
import static com.tradeprint.product.service.constant.AuthConstant.GRANT_TYPE;
import static com.tradeprint.product.service.constant.AuthConstant.X_ABC_WORKSPACE;
import static com.tradeprint.product.service.constant.AuthConstant.X_ABC_WORKSPACE_ENV;
import static com.tradeprint.product.service.constant.AuthConstant.X_TENANT;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.tradeprint.product.service.clients.retrofit.CimpressOauthClient;
import com.tradeprint.product.service.models.auth.CimpressAuthToken;
import com.tradeprint.product.service.models.config.TenantConfiguration;
import com.tradeprint.product.service.services.configuration.TenantConfigurationService;
import io.micrometer.common.util.StringUtils;
import java.io.IOException;
import java.net.HttpURLConnection;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;
import org.cache2k.Cache;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Interceptor for adding Cimpress authorization headers to outgoing requests. It retrieves the
 * Cimpress token from in memory cache and adds it as a header to the request.
 */
@Service
public class BackboneAuthInterceptor implements Interceptor {


  /**
   * Safety margin (in seconds) subtracted from the token's reported {@code expires_in} so the
   * cached token is refreshed slightly before it actually expires, covering clock skew and
   * requests already in flight when expiry is reached.
   */
  private static final long TOKEN_EXPIRY_BUFFER_SECONDS = 300;

  private final Cache<String, String> tenantBackboneTokenCache;
  private final TenantConfigurationService tenantConfigurationService;

  private final CimpressOauthClient cimpressOauthService;

  private final ObjectMapper objectMapper;

  @Value("${cimpress.oauth.audience}")
  private String audience;

  @Value("${cimpress.oauth.grant_type}")
  private String grantType;

  @Autowired
  public BackboneAuthInterceptor(
      Cache<String, String> tenantBackboneTokenCache,
      TenantConfigurationService tenantConfigurationService,
      CimpressOauthClient cimpressOauthService,
      ObjectMapper objectMapper) {
    this.tenantBackboneTokenCache = tenantBackboneTokenCache;
    this.tenantConfigurationService = tenantConfigurationService;
    this.cimpressOauthService = cimpressOauthService;
    this.objectMapper = objectMapper;
  }

  @Override
  public Response intercept(Chain chain) throws IOException {

    Request request = chain.request();

    // Extract the tenant information from the URL
    String tenant = request.header(X_TENANT);

    // Create New URL with ctoolsProjectKey as Tenant Value
    TenantConfiguration tenantConfiguration =
        tenantConfigurationService.getTenantConfiguration(tenant);

    String backboneToken = tenantBackboneTokenCache.get(tenant);

    if (StringUtils.isEmpty(backboneToken)) {
      backboneToken = getNewOAuthToken(tenant);
    }

    Request newRequest =
        request
            .newBuilder()
            .removeHeader(X_TENANT)
            .addHeader(X_ABC_WORKSPACE_ENV, tenantConfiguration.getBackboneWorkspaceEnv())
            .addHeader(X_ABC_WORKSPACE, tenantConfiguration.getBackboneWorkspace())
            .addHeader(AUTHORIZATION, AUTHORIZATION_BEARER_PREFIX + backboneToken)
            .build();

    Response response = chain.proceed(newRequest);

    boolean unauthorized =
        response.code() == HttpURLConnection.HTTP_UNAUTHORIZED
            || response.code() == HttpURLConnection.HTTP_FORBIDDEN;
    if (unauthorized) {
      String refreshedToken = getNewOAuthToken(tenant);
      Request modifiedRequest =
          newRequest
              .newBuilder()
              .header(AUTHORIZATION, AUTHORIZATION_BEARER_PREFIX + refreshedToken)
              .build();
      response.close();
      response = chain.proceed(modifiedRequest);
    }

    return response;
  }

  public String getNewOAuthToken(String tenant) throws IOException {
    CimpressAuthToken response =
        cimpressOauthService.getCimpressAuthToken(createOAuthTokenRequest(tenant)).execute().body();
    String cimpressAccessAuthToken = response.getAccessToken();
    cacheBackboneToken(tenant, cimpressAccessAuthToken, response.getExpiresIn());
    return cimpressAccessAuthToken;
  }

  /**
   * Caches the backbone token with an expiry derived from the token's own {@code expires_in} (minus
   * a safety buffer) rather than a fixed TTL. The cache's {@code expireAfterWrite} still acts as an
   * upper bound, so a longer-lived token is capped while a shorter-lived one expires on time. When
   * the lifetime is unknown the entry falls back to the cache default.
   */
  private void cacheBackboneToken(String tenant, String token, Long expiresInSeconds) {
    if (expiresInSeconds == null || expiresInSeconds <= 0) {
      tenantBackboneTokenCache.put(tenant, token);
      return;
    }
    long ttlMillis = Math.max(0, expiresInSeconds - TOKEN_EXPIRY_BUFFER_SECONDS) * 1000L;
    tenantBackboneTokenCache.invoke(
        tenant,
        entry -> {
          entry.setValue(token).setExpiryTime(entry.getStartTime() + ttlMillis);
          return null;
        });
  }

  private JsonNode createOAuthTokenRequest(String tenant) {
    // Get tenant configuration
    TenantConfiguration tenantConfiguration =
        tenantConfigurationService.getTenantConfiguration(tenant);
    ObjectNode authTokenRequest = objectMapper.createObjectNode();
    authTokenRequest.put(AUDIENCE, audience);
    authTokenRequest.put(GRANT_TYPE, grantType);
    authTokenRequest.put(CLIENT_ID, tenantConfiguration.getBackboneClientId());
    authTokenRequest.put(CLIENT_SECRET, tenantConfiguration.getBackboneClientSecret());

    return authTokenRequest;
  }
}
