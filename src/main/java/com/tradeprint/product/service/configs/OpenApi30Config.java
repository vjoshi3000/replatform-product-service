package com.tradeprint.product.service.configs;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.SpecVersion;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.parameters.HeaderParameter;
import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.OAuthFlows;
import io.swagger.v3.oas.models.security.Scopes;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;
import java.util.List;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration class for configuring OpenAPI 3.0 (Swagger) documentation for the Product
 * Management module.
 */
@Configuration
public class OpenApi30Config {

  private final String moduleName = "Tradeprint Product Management";
  private final String apiVersion = "v0";
  private final String bearerAuthSecuritySchemeName = "bearerAuth";
  private final String auth0SecuritySchemeName = "auth0";
  private final String contactEmail = "tp-dev@tradeprint.co.uk";
  private final String contactName = "Tradeprint Development";
  private final String headSuccessDesc = "**SUCCESSFULLY** able to retrieve the resource";
  final String description =
      " This API provides a comprehensive set of operations for managing Product. \n"
          + "    \n Users can create, retrieve, update, and delete Product.\n"
          + "  ";

  /**
   * Customizes and provides the OpenAPI configuration for the Product Management API.
   *
   * @return OpenAPI instance configured for the Product Management API.
   */
  @Bean
  public OpenAPI customOpenApi(@Value("${server.servlet.context-path}") String contextPath) {
    final String apiTitle = String.format("%s API", StringUtils.capitalize(moduleName));
    final Contact contact = new Contact();

    contact.setEmail(contactEmail);
    contact.setName(contactName);
    return new OpenAPI()
        .specVersion(SpecVersion.V31)
        .addServersItem(new Server().url(contextPath))
        .addSecurityItem(new SecurityRequirement().addList(bearerAuthSecuritySchemeName))
        .addSecurityItem(new SecurityRequirement().addList(auth0SecuritySchemeName))
        .addSecurityItem(new SecurityRequirement().addList("BASIC_AUTH"))
        .components(
            new Components()
                .addSecuritySchemes(
                    bearerAuthSecuritySchemeName,
                    new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT"))
                .addSecuritySchemes(
                    auth0SecuritySchemeName,
                    new SecurityScheme()
                        .type(SecurityScheme.Type.OAUTH2)
                        .description("Authentication with Auth0")
                        .flows(
                            new OAuthFlows()
                                .implicit(
                                    new OAuthFlow()
                                        .authorizationUrl("https://cimpress.auth0.com/authorize")
                                        .scopes(new Scopes()))))
                .addSecuritySchemes(
                    "BASIC_AUTH",
                    new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("basic")
                        .description("Username and password authentication")))
        .info(
            new Info()
                .title(apiTitle)
                .version(apiVersion)
                .contact(contact)
                .description(description))
        .tags(
            List.of(
                new Tag().name("Pricing").description("Operations related to Product pricing"),
                new Tag().name("Indexing").description("Operations related to Product indexing"),
                new Tag().name("Cms-Sync").description("Operations related to Product Sync"),
                new Tag().name("Category").description("Operations related to Product Category"),
                new Tag().name("Sitemap").description("Operations related to Product Sitemap"),
                new Tag()
                    .name("Selection")
                    .description("Operations related to Product selection")));
  }

  @Bean
  public GroupedOpenApi paymentApi() {
    return GroupedOpenApi.builder()
        .group("Product APIs")
        .pathsToMatch("/v0/**")
        .addOperationCustomizer(customOperationCustomizer())
        .build();
  }

  /**
   * Handler method names for which the X-Correlation-ID header should be documented as optional in
   * Swagger (these routes are also exempt from auth/correlation-id enforcement).
   */
  private static final Set<String> CORRELATION_ID_OPTIONAL_METHODS =
      Set.of("getCoreServiceToken", "expandedProductSelection");

  private OperationCustomizer customOperationCustomizer() {
    return (operation, handlerMethod) -> {
      boolean correlationIdRequired =
          !CORRELATION_ID_OPTIONAL_METHODS.contains(handlerMethod.getMethod().getName());
      operation.addParametersItem(
          new HeaderParameter()
              .name("X-Correlation-ID")
              .description("Correlation ID for the request identification and Logging purposes")
              .example("123e4567-e89b-12d3-a456-426614174000")
              .required(correlationIdRequired));
      return operation;
    };
  }
}
