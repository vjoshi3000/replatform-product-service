package com.tradeprint.product.service.configs;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.introspect.VisibilityChecker;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.tradeprint.product.service.clients.retrofit.CimpressOauthClient;
import com.tradeprint.product.service.clients.retrofit.CommercetoolsClient;
import com.tradeprint.product.service.clients.retrofit.CommercetoolsOauthClient;
import com.tradeprint.product.service.clients.retrofit.ContentfulGraphqlClient;
import com.tradeprint.product.service.clients.retrofit.EcommerceDeliveryOptionClient;
import com.tradeprint.product.service.clients.retrofit.ProductConfigurationClient;
import com.tradeprint.product.service.clients.retrofit.ProductSelectorApiClient;
import com.tradeprint.product.service.clients.retrofit.WebsitePricingServiceClient;
import com.tradeprint.product.service.interceptors.CoreAuthInterceptor;
import com.tradeprint.product.service.interceptors.CtoolsAuthInterceptor;
import com.tradeprint.product.service.interceptors.OkhttpInterceptor;
import com.tradeprint.product.service.interceptors.OutgoingRequestCorrelationIdInterceptor;
import com.tradeprint.product.service.models.commercetools.Category;
import com.tradeprint.product.service.models.serializer.CategoryArraySerializer;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import retrofit2.Retrofit;
import retrofit2.converter.jackson.JacksonConverterFactory;

/** Configuration class for setting up Retrofit clients and related configurations. */
@Configuration
public class RetrofitConfiguration {

  private final OkhttpInterceptor interceptor;

  @Autowired private OutgoingRequestCorrelationIdInterceptor correlationIdInterceptor;

  public RetrofitConfiguration(OkhttpInterceptor interceptor) {
    this.interceptor = interceptor;
  }

  /**
   * Configures and provides a Retrofit client for the Cimpress OAuth Client API.
   *
   * @param cimpressAuthUrl Base URL for Cimpress API.
   * @return CimpressOauthClient configured with Retrofit.
   */
  @Bean
  CimpressOauthClient provideCimpressOauthClient(
      @Value("${cimpress.oauth.base.url}") String cimpressAuthUrl) {

    OkHttpClient httpClient =
        new OkHttpClient.Builder()
            .addInterceptor(interceptor)
            .readTimeout(30, TimeUnit.SECONDS)
            .build();

    Retrofit retrofit =
        new Retrofit.Builder()
            .baseUrl(cimpressAuthUrl)
            .addConverterFactory(JacksonConverterFactory.create())
            .client(httpClient)
            .build();

    return retrofit.create(CimpressOauthClient.class);
  }

  /**
   * Configures and provides a Retrofit client for the Commercetools OAuth API.
   *
   * @param mapper ObjectMapper for JSON serialization/deserialization.
   * @param ctoolsAuthUrl URL for Commercetools OAuth API.
   * @return CommercetoolsOauthClient configured with Retrofit.
   */
  @Bean
  CommercetoolsOauthClient provideCommercetoolsOauthClient(
      ObjectMapper mapper, @Value("${commercetools.auth.url}") String ctoolsAuthUrl) {

    OkHttpClient httpClient =
        new OkHttpClient.Builder()
            .addInterceptor(correlationIdInterceptor)
            .addInterceptor(this.interceptor)
            .readTimeout(30, TimeUnit.SECONDS)
            .build();

    Retrofit retrofit =
        new Retrofit.Builder()
            .baseUrl(ctoolsAuthUrl)
            .addConverterFactory(JacksonConverterFactory.create(mapper))
            .client(httpClient)
            .build();

    return retrofit.create(CommercetoolsOauthClient.class);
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
      CoreAuthInterceptor authInterceptor,
      ObjectMapper mapper,
      @Value("${ecommerce.delivery.options}") String url) {

    OkHttpClient httpClient =
        new OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(interceptor)
            .readTimeout(30, TimeUnit.SECONDS)
            .build();

    Retrofit retrofit =
        new Retrofit.Builder()
            .baseUrl(url)
            .addConverterFactory(JacksonConverterFactory.create(mapper))
            .client(httpClient)
            .build();

    return retrofit.create(EcommerceDeliveryOptionClient.class);
  }

  @Bean
  ProductConfigurationClient provideProductConfigurationClient(
      CoreAuthInterceptor authInterceptor,
      ObjectMapper mapper,
      @Value("${product.configuration-service}") String productConfigurationBaseUrl) {

    OkHttpClient httpClient =
        new OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(interceptor)
            .readTimeout(30, TimeUnit.SECONDS)
            .build();

    Retrofit retrofit =
        new Retrofit.Builder()
            .baseUrl(productConfigurationBaseUrl)
            .addConverterFactory(JacksonConverterFactory.create(mapper))
            .client(httpClient)
            .build();

    return retrofit.create(ProductConfigurationClient.class);
  }

  @Bean
  WebsitePricingServiceClient provideWebsitePricingClient(
      CoreAuthInterceptor authInterceptor,
      ObjectMapper mapper,
      @Value("${product.catalog.url}") String url) {

    OkHttpClient httpClient =
        new OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(interceptor)
            .readTimeout(30, TimeUnit.SECONDS)
            .build();

    Retrofit retrofit =
        new Retrofit.Builder()
            .baseUrl(url)
            .addConverterFactory(JacksonConverterFactory.create(mapper))
            .client(httpClient)
            .build();

    return retrofit.create(WebsitePricingServiceClient.class);
  }

  // TODO: Please Ignore this part. This will soon be deprecated as FE will no longer use this
  // Endpoint.
  @Bean
  ProductSelectorApiClient provideProductSelectorApiClient(
      CoreAuthInterceptor authInterceptor,
      ObjectMapper objectMapper,
      @Value("${product.selector}") String url) {
    OkHttpClient httpClient =
        new OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(interceptor)
            .readTimeout(30, TimeUnit.SECONDS)
            .build();

    Retrofit retrofit =
        new Retrofit.Builder()
            .baseUrl(url)
            .addConverterFactory(JacksonConverterFactory.create(objectMapper))
            .client(httpClient)
            .build();

    return retrofit.create(ProductSelectorApiClient.class);
  }

  @Bean
  ContentfulGraphqlClient provideContentfulGraphqlClient(
      ObjectMapper mapper, @Value("${contentful.graphql.url}") String url) {

    OkHttpClient httpClient =
        new OkHttpClient.Builder()
            .addInterceptor(interceptor)
            .readTimeout(30, TimeUnit.SECONDS)
            .build();

    Retrofit retrofit =
        new Retrofit.Builder()
            .baseUrl(url)
            .addConverterFactory(JacksonConverterFactory.create(mapper))
            .client(httpClient)
            .build();

    return retrofit.create(ContentfulGraphqlClient.class);
  }

  /**
   * Creates an {@link ObjectMapper} bean with specific configuration for JSON processing. Disables
   * failing on unknown properties and sets visibility for fields.
   *
   * @return an {@link ObjectMapper} instance
   */
  @Bean
  ObjectMapper provideObjectMapper() {
    ObjectMapper mapper = new ObjectMapper();
    mapper.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
    mapper.setVisibility(
        VisibilityChecker.Std.defaultInstance().withFieldVisibility(JsonAutoDetect.Visibility.ANY));

    SimpleModule module = new SimpleModule(); // Create a module for custom serialization
    module.addSerializer(
        Category[].class, new CategoryArraySerializer()); // Register the custom serializer
    mapper.registerModule(module); // Register the module to the ObjectMapper

    return mapper;
  }
}
