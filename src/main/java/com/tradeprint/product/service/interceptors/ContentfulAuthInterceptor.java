package com.tradeprint.product.service.interceptors;

import com.tradeprint.product.service.models.config.TenantConfiguration;
import com.tradeprint.product.service.services.configuration.TenantConfigurationService;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import okhttp3.HttpUrl;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ContentfulAuthInterceptor implements Interceptor {

  private final TenantConfigurationService tenantConfigurationService;

  @NotNull
  @Override
  public Response intercept(@NotNull Chain chain) throws IOException {
    Request originalRequest = chain.request();
    String tenant = originalRequest.header("X-Tenant");

    TenantConfiguration tenantConfiguration =
        tenantConfigurationService.getTenantConfiguration(tenant);

    HttpUrl originalUrl = originalRequest.url();
    String newPath =
        originalUrl
            .encodedPath()
            .replace("%7BspaceId%7D", tenantConfiguration.getContentfulSpaceId())
            .replace("%7BenvironmentId%7D", tenantConfiguration.getContentfulEnvironment());

    HttpUrl newUrl = originalUrl.newBuilder().encodedPath(newPath).build();

    /*
     * Select API token based on URL host:
     * - Use CMA token for Content Management API endpoints (e.g. api.contentful.com)
     * - Use CDA token for Content Delivery and GraphQL endpoints
     */
    String token =
        newUrl.host().contains("api.contentful.com")
            ? tenantConfiguration.getContentfulCmaToken()
            : tenantConfiguration.getContentfulCdaToken();

    Request newRequest =
        originalRequest
            .newBuilder()
            .url(newUrl.toString())
            .removeHeader("X-Tenant")
            .header("Authorization", "Bearer " + token)
            .build();

    return chain.proceed(newRequest);
  }
}
