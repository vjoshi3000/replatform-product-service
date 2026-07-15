package com.tradeprint.product.service.configs;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.introspect.VisibilityChecker;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.tradeprint.product.service.clients.retrofit.BackboneClient;
import com.tradeprint.product.service.clients.retrofit.CimpressOauthClient;
import com.tradeprint.product.service.clients.retrofit.CimpressResourceClient;
import com.tradeprint.product.service.clients.retrofit.CommercetoolsClient;
import com.tradeprint.product.service.clients.retrofit.CommercetoolsOauthClient;
import com.tradeprint.product.service.clients.retrofit.ContentfulClient;
import com.tradeprint.product.service.clients.retrofit.ContentfulGraphqlClient;
import com.tradeprint.product.service.clients.retrofit.CoreServiceAuthClient;
import com.tradeprint.product.service.clients.retrofit.EcommerceDeliveryOptionClient;
import com.tradeprint.product.service.clients.retrofit.LambdaClient;
import com.tradeprint.product.service.clients.retrofit.ProductConfigurationClient;
import com.tradeprint.product.service.clients.retrofit.ProductOrchestrationClient;
import com.tradeprint.product.service.clients.retrofit.ProductSelectorApiClient;
import com.tradeprint.product.service.clients.retrofit.ProofPdfClient;
import com.tradeprint.product.service.clients.retrofit.RecommenderClient;
import com.tradeprint.product.service.clients.retrofit.SlackApiClient;
import com.tradeprint.product.service.clients.retrofit.WebsitePricingServiceClient;
import com.tradeprint.product.service.interceptors.BackboneAuthInterceptor;
import com.tradeprint.product.service.interceptors.ContentfulAuthInterceptor;
import com.tradeprint.product.service.interceptors.CoreAuthInterceptor;
import com.tradeprint.product.service.interceptors.CtoolsAuthInterceptor;
import com.tradeprint.product.service.interceptors.LambdaAuthInterceptor;
import com.tradeprint.product.service.interceptors.OkhttpInterceptor;
import com.tradeprint.product.service.interceptors.OutgoingRequestCorrelationIdInterceptor;
import com.tradeprint.product.service.interceptors.RecommenderAuthInterceptor;
import com.tradeprint.product.service.models.commercetools.Category;
import com.tradeprint.product.service.models.contentful.ContentfulEntry;
import com.tradeprint.product.service.models.contentful.ContentfulProduct;
import com.tradeprint.product.service.models.serializer.CategoryArraySerializer;
import com.tradeprint.product.service.models.serializer.ContentfulEntryDeserializer;
import com.tradeprint.product.service.models.serializer.ContentfulProductDeserializer;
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
        .addConverterFactory(JacksonConverterFactory.create(provideObjectMapper()))
        .client(client)
        .build();
  }

  @Bean
  CimpressOauthClient provideCimpressOauthClient(@Value("${cimpress.oauth.base.url}") String url) {
    return createRetrofit(url, createHttpClient()).create(CimpressOauthClient.class);
  }

  @Bean
  RecommenderClient provideRecommenderServiceClient(
      @Value("${recommender-service.url}") String url,
      RecommenderAuthInterceptor recommenderAuthInterceptor) {
    OkHttpClient.Builder builder =
        new OkHttpClient.Builder()
            .addInterceptor(recommenderAuthInterceptor)
            .addInterceptor(correlationIdInterceptor)
            .addInterceptor(interceptor)
            .readTimeout(30, TimeUnit.SECONDS);

    return createRetrofit(url, builder.build()).create(RecommenderClient.class);
  }

  @Bean
  CommercetoolsOauthClient provideCommercetoolsOauthClient(
      @Value("${commercetools.auth.url}") String url) {
    return createRetrofit(url, createHttpClient()).create(CommercetoolsOauthClient.class);
  }

  @Bean
  CommercetoolsClient provideCommercetoolsClient(
      CtoolsAuthInterceptor ctoolsAuthInterceptor,
      @Value("${commercetools.base.url}") String ctoolsUrl) {
    return createRetrofit(ctoolsUrl, createHttpClient(ctoolsAuthInterceptor))
        .create(CommercetoolsClient.class);
  }

  @Bean
  BackboneClient provideBackboneClient(
      BackboneAuthInterceptor backboneAuthInterceptor,
      ObjectMapper mapper,
      @Value("${backbone.url}") String backboneUrl) {
    return createRetrofit(backboneUrl, createHttpClient(backboneAuthInterceptor))
        .create(BackboneClient.class);
  }

  @Bean
  LambdaClient provideLambdaClient(
      LambdaAuthInterceptor lambdaAuthInterceptor,
      @Value("${sitemap.lambda.url}") String lambdaBaseUrl) {
    return createRetrofit(lambdaBaseUrl, createHttpClient(lambdaAuthInterceptor))
        .create(LambdaClient.class);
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
  CimpressResourceClient provideCimpressResourceClient(CoreAuthInterceptor coreAuthInterceptor) {
    // Retrofit refuses to build without a base url, but this client only ever calls absolute
    // @Url values taken from upstream responses. The reserved .invalid host makes any
    // accidental relative call fail at DNS instead of silently hitting a real service.
    return createRetrofit("https://unused.invalid/", createHttpClient(coreAuthInterceptor))
        .create(CimpressResourceClient.class);
  }

  @Bean
  ProductSelectorApiClient provideProductSelectorApiClient(
      @Value("${product.selector}") String url, CoreAuthInterceptor coreAuthInterceptor) {
    return createRetrofit(url, createHttpClient(coreAuthInterceptor))
        .create(ProductSelectorApiClient.class);
  }

  @Bean
  ContentfulGraphqlClient provideContentfulGraphqlClient(
      @Value("${contentful.graphql.url}") String url,
      ContentfulAuthInterceptor contentfulAuthInterceptor) {
    return createRetrofit(url, createHttpClient(contentfulAuthInterceptor))
        .create(ContentfulGraphqlClient.class);
  }

  @Bean
  ContentfulClient provideContentfulClient(
      @Value("${contentful.base.url}") String url,
      ContentfulAuthInterceptor contentfulAuthInterceptor) {
    return createRetrofit(url, createHttpClient(contentfulAuthInterceptor))
        .create(ContentfulClient.class);
  }

  @Bean
  ProductOrchestrationClient provideProductOrchestrationClient(
      @Value("${product.orchestration-service}") String url,
      CoreAuthInterceptor coreAuthInterceptor) {
    return createRetrofit(url, createHttpClient(coreAuthInterceptor))
        .create(ProductOrchestrationClient.class);
  }

  @Bean
  ProofPdfClient provideProofPdfClient() {
    return createRetrofit("https://unused.invalid/", createHttpClient())
        .create(ProofPdfClient.class);
  }

  @Bean
  SlackApiClient provideSlackApiClient(@Value("${slack.base-url}") String url) {
    return createRetrofit(url, createHttpClient()).create(SlackApiClient.class);
  }

  @Bean
  CoreServiceAuthClient provideCoreServiceAuthClient(
      @Value("${core-service.auth.url}") String url) {
    return createRetrofit(url, createHttpClient()).create(CoreServiceAuthClient.class);
  }

  @Bean
  ObjectMapper provideObjectMapper() {
    ObjectMapper mapper = new ObjectMapper();
    mapper.registerModule(new JavaTimeModule());
    mapper.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
    mapper.setVisibility(
        VisibilityChecker.Std.defaultInstance().withFieldVisibility(JsonAutoDetect.Visibility.ANY));
    SimpleModule module = new SimpleModule();
    module.addSerializer(Category[].class, new CategoryArraySerializer());
    module.addDeserializer(ContentfulEntry.class, new ContentfulEntryDeserializer());
    module.addDeserializer(ContentfulProduct.class, new ContentfulProductDeserializer());

    mapper.registerModule(module);

    return mapper;
  }
}
