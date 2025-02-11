package com.tradeprint.product.service.configs;

import com.tradeprint.product.service.interceptors.IncomingRequestInterceptor;
import lombok.AllArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Configuration class for configuring Cross-Origin Resource Sharing (CORS) in the application. */
@Configuration
@AllArgsConstructor
public class WebConfig {
  private final IncomingRequestInterceptor incomingRequestInterceptor;

  /**
   * Configures CORS (Cross-Origin Resource Sharing) for the application.
   *
   * @return WebMvcConfigurer instance providing CORS configuration.
   */
  @Bean
  public WebMvcConfigurer corsConfigurer() {
    return new WebMvcConfigurer() {
      @Override
      public void addCorsMappings(@NotNull CorsRegistry registry) {
        registry
            .addMapping("/**")
            .allowedHeaders("*")
            .allowedMethods("GET", "POST", "HEAD", "DELETE")
            .allowedOrigins("*");
      }

      @Override
      public void addInterceptors(InterceptorRegistry registry) {
        WebMvcConfigurer.super.addInterceptors(registry);
        registry.addInterceptor(incomingRequestInterceptor);
      }
    };
  }
}
