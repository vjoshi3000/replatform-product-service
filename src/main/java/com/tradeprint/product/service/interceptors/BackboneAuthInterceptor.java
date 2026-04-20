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
      getNewOAuthToken(tenant);
      Request modifiedRequest =
          request
              .newBuilder()
              .addHeader(AUTHORIZATION, AUTHORIZATION_BEARER_PREFIX + backboneToken)
              .build();
      response = chain.proceed(modifiedRequest);
    }

    return response;
  }

  public String getNewOAuthToken(String tenant) throws IOException {
    CimpressAuthToken response =
        cimpressOauthService.getCimpressAuthToken(createOAuthTokenRequest(tenant)).execute().body();
    String cimpressAccessAuthToken = response.getAccessToken();
    tenantBackboneTokenCache.put(tenant, cimpressAccessAuthToken);
    return cimpressAccessAuthToken;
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
