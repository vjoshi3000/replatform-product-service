package com.tradeprint.product.service.configs;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.introspect.VisibilityChecker;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.nimbusds.jose.shaded.gson.Gson;
import com.nimbusds.jose.shaded.gson.GsonBuilder;
import com.tradeprint.product.service.clients.retrofit.CimpressOauthClient;
import com.tradeprint.product.service.clients.retrofit.CommercetoolsClient;
import com.tradeprint.product.service.clients.retrofit.CommercetoolsOauthClient;
import com.tradeprint.product.service.clients.retrofit.ContentfulClient;
import com.tradeprint.product.service.clients.retrofit.ContentfulGraphqlClient;
import com.tradeprint.product.service.clients.retrofit.EcommerceDeliveryOptionClient;
import com.tradeprint.product.service.clients.retrofit.ProductConfigurationClient;
import com.tradeprint.product.service.clients.retrofit.ProductOrchestartionClient;
import com.tradeprint.product.service.clients.retrofit.ProductSelectorApiClient;
import com.tradeprint.product.service.clients.retrofit.WebsitePricingServiceClient;
import com.tradeprint.product.service.interceptors.ContentfulAuthInterceptor;
import com.tradeprint.product.service.interceptors.CoreAuthInterceptor;
import com.tradeprint.product.service.interceptors.CtoolsAuthInterceptor;
import com.tradeprint.product.service.interceptors.OkhttpInterceptor;
import com.tradeprint.product.service.interceptors.OutgoingRequestCorrelationIdInterceptor;
import com.tradeprint.product.service.models.ContentfulEntry;
import com.tradeprint.product.service.models.ContentfulEntryDeserializer;

import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import retrofit2.Retrofit;
import retrofit2.converter.jackson.JacksonConverterFactory;

/**
 * Configuration class responsible for setting up Retrofit clients with necessary interceptors and
 * HTTP configurations.
 */
@Configuration
@RequiredArgsConstructor
public class RetrofitConfiguration {

  private final OkhttpInterceptor interceptor;
  private final OutgoingRequestCorrelationIdInterceptor correlationIdInterceptor;

  /** ObjectMapper instance configured to ignore unknown properties and enable field visibility. */
  private final ObjectMapper objectMapper =
      new ObjectMapper()
          .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
          .setVisibility(
              VisibilityChecker.Std.defaultInstance()
                  .withFieldVisibility(JsonAutoDetect.Visibility.ANY));

  /**
   * Creates a configured OkHttpClient instance with the given interceptors.
   *
   * @param additionalInterceptors Optional additional interceptors to be added.
   * @return Configured OkHttpClient instance.
   */
  private OkHttpClient createHttpClient(Interceptor... additionalInterceptors) {
    OkHttpClient.Builder builder =
        new OkHttpClient.Builder()
            .addInterceptor(correlationIdInterceptor)
            .addInterceptor(interceptor)
            .readTimeout(30, TimeUnit.SECONDS);

    for (Interceptor additionalInterceptor : additionalInterceptors) {
      builder.addInterceptor(additionalInterceptor);
    }

    return builder.build();
  }

  /**
   * Creates a configured Retrofit instance with Jackson support.
   *
   * @param baseUrl The base URL for the service.
   * @param client The OkHttpClient instance to be used.
   * @return Configured Retrofit instance.
   */
  private Retrofit createRetrofit(String baseUrl, OkHttpClient client) {
    return new Retrofit.Builder()
        .baseUrl(baseUrl)
        .addConverterFactory(JacksonConverterFactory.create(objectMapper))
        .client(client)
        .build();
  }

  @Bean
  CimpressOauthClient provideCimpressOauthClient(@Value("${cimpress.oauth.base.url}") String url) {
    return createRetrofit(url, createHttpClient()).create(CimpressOauthClient.class);
  }

  @Bean
  CommercetoolsOauthClient provideCommercetoolsOauthClient(
      @Value("${commercetools.auth.url}") String url) {
    return createRetrofit(url, createHttpClient()).create(CommercetoolsOauthClient.class);
  }

  @Bean
  CommercetoolsClient provideCommercetoolsClient(
      CtoolsAuthInterceptor ctoolsAuthInterceptor,
      ObjectMapper mapper,
      @Value("${commercetools.base.url}") String ctoolsUrl) {

    OkHttpClient httpClient =
        new OkHttpClient.Builder()
            .addInterceptor(correlationIdInterceptor)
            .addInterceptor(ctoolsAuthInterceptor)
            .addInterceptor(this.interceptor)
            .readTimeout(30, TimeUnit.SECONDS)
            .build();

    Retrofit retrofit =
        new Retrofit.Builder()
            .baseUrl(ctoolsUrl)
            .addConverterFactory(JacksonConverterFactory.create(mapper))
            .client(httpClient)
            .build();

    return retrofit.create(CommercetoolsClient.class);
  }

  @Bean
  EcommerceDeliveryOptionClient provideEDOClient(
      @Value("${ecommerce.delivery.options}") String url, CoreAuthInterceptor coreAuthInterceptor) {
    return createRetrofit(url, createHttpClient(coreAuthInterceptor))
        .create(EcommerceDeliveryOptionClient.class);
  }

  @Bean
  ProductConfigurationClient provideProductConfigurationClient(
      @Value("${product.configuration-service}") String url,
      CoreAuthInterceptor coreAuthInterceptor) {
    return createRetrofit(url, createHttpClient(coreAuthInterceptor))
        .create(ProductConfigurationClient.class);
  }

  @Bean
  WebsitePricingServiceClient provideWebsitePricingServiceClient(
      @Value("${product.catalog.url}") String url, CoreAuthInterceptor coreAuthInterceptor) {
    return createRetrofit(url, createHttpClient(coreAuthInterceptor))
        .create(WebsitePricingServiceClient.class);
  }

  @Bean
  ProductSelectorApiClient provideProductSelectorApiClient(
      @Value("${product.selector}") String url, CoreAuthInterceptor coreAuthInterceptor) {
    return createRetrofit(url, createHttpClient(coreAuthInterceptor))
        .create(ProductSelectorApiClient.class);
  }

  @Bean
  ContentfulGraphqlClient provideContentfulGraphqlClient(
      @Value("${contentful.graphql.url}") String url) {
    return createRetrofit(url, createHttpClient()).create(ContentfulGraphqlClient.class);
  }

  @Bean
  ContentfulClient provideContentfulClient(
      @Value("${contentful.base.url}") String url,
      ContentfulAuthInterceptor contentfulAuthInterceptor) {
    ObjectMapper objectMapper = new ObjectMapper();

    SimpleModule module = new SimpleModule();
    module.addDeserializer(ContentfulEntry.class, new ContentfulEntryDeserializer());
    objectMapper.registerModule(module);

    Retrofit retrofit =
            new Retrofit.Builder()
                    .baseUrl(url)
            .addConverterFactory(JacksonConverterFactory.create(objectMapper))
            .client(createHttpClient(contentfulAuthInterceptor))
            .build();

    return retrofit.create(ContentfulClient.class);

  }

  @Bean
  ProductOrchestartionClient provideProductOrchestrationClient(
      @Value("${product.orchestration-service}") String url,
      CoreAuthInterceptor coreAuthInterceptor) {
    return createRetrofit(url, createHttpClient(coreAuthInterceptor))
        .create(ProductOrchestartionClient.class);
  }
}
