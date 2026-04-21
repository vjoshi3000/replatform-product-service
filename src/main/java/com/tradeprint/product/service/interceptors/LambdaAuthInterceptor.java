package com.tradeprint.product.service.interceptors;

import static com.tradeprint.product.service.constant.AuthConstant.X_SITEMAP_SECRET;

import com.tradeprint.product.service.models.config.TenantConfiguration;
import com.tradeprint.product.service.services.configuration.TenantConfigurationService;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LambdaAuthInterceptor implements Interceptor {
  private final TenantConfigurationService tenantConfigurationService;

  @Value("${sitemap.tenant:tradeprint-prod}")
  private String tenant;

  @NotNull
  @Override
  public Response intercept(@NotNull Chain chain) throws IOException {
    Request originalRequest = chain.request();

    TenantConfiguration config = tenantConfigurationService.getTenantConfiguration(tenant);
    String secret = config.getSitemapSecret();

    if (secret == null) {
      throw new IOException("Sitemap secret is missing in tenant configuration");
    }

    Request newRequest = originalRequest.newBuilder().header(X_SITEMAP_SECRET, secret).build();

    return chain.proceed(newRequest);
  }
}
