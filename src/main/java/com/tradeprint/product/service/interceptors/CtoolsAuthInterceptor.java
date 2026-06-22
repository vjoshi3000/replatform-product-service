package com.tradeprint.product.service.interceptors;

import static com.tradeprint.product.service.constant.AuthConstant.AUTHORIZATION;
import static com.tradeprint.product.service.constant.AuthConstant.AUTHORIZATION_BASIC_PREFIX;
import static com.tradeprint.product.service.constant.AuthConstant.AUTHORIZATION_BEARER_PREFIX;
import static com.tradeprint.product.service.constant.AuthConstant.CLIENT_CREDENTIALS;
import static com.tradeprint.product.service.constant.CommonConstant.DEFAULT;

import com.tradeprint.product.service.clients.retrofit.CommercetoolsOauthClient;
import com.tradeprint.product.service.models.auth.CommercetoolsAuthToken;
import com.tradeprint.product.service.models.config.TenantConfiguration;
import com.tradeprint.product.service.services.configuration.TenantConfigurationService;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import okhttp3.HttpUrl;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;
import org.apache.commons.lang3.StringUtils;
import org.cache2k.Cache;
import org.springframework.stereotype.Service;

/**
 * Interceptor for adding Commercetool authorization headers to outgoing requests. It retrieves the
 * Commercetool token from in memory Cache based on the tenant extracted from the request URL.
 */
@Service
@RequiredArgsConstructor
public class CtoolsAuthInterceptor implements Interceptor {

  /**
   * Safety margin (in seconds) subtracted from the token's reported {@code expires_in} so the
   * cached token is refreshed slightly before it actually expires, covering clock skew and requests
   * already in flight when expiry is reached.
   */
  private static final long TOKEN_EXPIRY_BUFFER_SECONDS = 300;

  private final Cache<String, String> tenantCommercetoolTokenCache;
  private final TenantConfigurationService tenantConfigurationService;
  private final CommercetoolsOauthClient commercetoolsOauthClient;

  /**
   * Intercepts the request and adds Commercetool authorization header with the token retrieved from
   * AWS Secrets Manager.
   *
   * @param chain The interceptor chain.
   * @return The response from the intercepted request.
   * @throws IOException If an I/O exception occurs.
   */
  @Override
  public Response intercept(Chain chain) throws IOException {
    Request request = chain.request();
    String originalUrl = request.url().toString();

    // Extract the tenant information from the URL
    String tenant = extractTenantFromUrl(originalUrl);

    // Create New URL with ctoolsProjectKey as Tenant Value
    TenantConfiguration tenantConfiguration =
        tenantConfigurationService.getTenantConfiguration(tenant);
    HttpUrl newUrl =
        request
            .url()
            .newBuilder()
            .setPathSegment(0, tenantConfiguration.getCtoolsProjectKey())
            .build();

    // Get the commercetool token, either from the cache or by requesting a new one
    String commercetoolToken = tenantCommercetoolTokenCache.get(tenant);
    if (StringUtils.isEmpty(commercetoolToken)) {
      commercetoolToken = getNewCommercetoolToken(tenant);
    }

    // Build the request with the correct URL and authorization token
    Request newRequest =
        request
            .newBuilder()
            .addHeader(AUTHORIZATION, AUTHORIZATION_BEARER_PREFIX + commercetoolToken)
            .url(newUrl.toString())
            .build();

    // Proceed with the new request
    Response response = chain.proceed(newRequest);

    // If unauthorized, try to get a new token and retry the request
    boolean unauthorized = response.code() == HttpURLConnection.HTTP_UNAUTHORIZED;
    if (unauthorized) {
      // Retry with a new token
      commercetoolToken = getNewCommercetoolToken(tenant);
      newRequest =
          request
              .newBuilder()
              .addHeader(AUTHORIZATION, AUTHORIZATION_BEARER_PREFIX + commercetoolToken)
              .url(newUrl.toString())
              .build();
      response.close();
      response = chain.proceed(newRequest);
    }

    return response;
  }

  /**
   * Retrieves the Commercetool token from AWS Secrets Manager for the specified tenant.
   *
   * @param tenant The tenant identifier.
   * @return The Commercetool token.
   */
  public String getNewCommercetoolToken(String tenant) throws IOException {
    String clientId = tenantConfigurationService.getTenantConfiguration(tenant).getCtoolsClientId();
    String clientSecret =
        tenantConfigurationService.getTenantConfiguration(tenant).getCtoolsSecret();
    String credentials = clientId + ":" + clientSecret;
    String base64EncodedCredentials = Base64.getEncoder().encodeToString(credentials.getBytes());
    String authorizationHeader = AUTHORIZATION_BASIC_PREFIX + base64EncodedCredentials;

    CommercetoolsAuthToken response =
        commercetoolsOauthClient
            .getCtoolsAuthToken(CLIENT_CREDENTIALS, authorizationHeader)
            .execute()
            .body();
    String commercetoolsAuthToken = response.getAccessToken();
    cacheCommercetoolToken(tenant, commercetoolsAuthToken, response.getExpiresIn());
    return commercetoolsAuthToken;
  }

  /**
   * Caches the commercetools token with an expiry derived from the token's own {@code expires_in}
   * (minus a safety buffer) rather than a fixed TTL. The cache's {@code expireAfterWrite} still
   * acts as an upper bound, so a longer-lived token is capped while a shorter-lived one expires on
   * time. When the lifetime is unknown the entry falls back to the cache default.
   */
  private void cacheCommercetoolToken(String tenant, String token, Long expiresInSeconds) {
    if (expiresInSeconds == null || expiresInSeconds <= 0) {
      tenantCommercetoolTokenCache.put(tenant, token);
      return;
    }
    long ttlMillis = Math.max(0, expiresInSeconds - TOKEN_EXPIRY_BUFFER_SECONDS) * 1000L;
    tenantCommercetoolTokenCache.invoke(
        tenant,
        entry -> {
          entry.setValue(token).setExpiryTime(entry.getStartTime() + ttlMillis);
          return null;
        });
  }

  /**
   * Extracts the tenant identifier from the URL.
   *
   * @param url The request URL.
   * @return The extracted tenant identifier.
   */
  private String extractTenantFromUrl(String url) {
    // Use a regular expression to extract the tenant from the URL
    Pattern pattern = Pattern.compile("https://[^/]+/([^/]+)/");
    Matcher matcher = pattern.matcher(url);

    if (matcher.find()) {
      return matcher.group(1);
    } else {
      return DEFAULT; // Default tenant if not found in the URL
    }
  }
}
