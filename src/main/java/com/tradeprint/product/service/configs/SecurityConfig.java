package com.tradeprint.product.service.configs;

import com.tradeprint.product.service.utils.aws.AwsSecretManager;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

  private final AwsSecretManager awsSecretManager;

  @Value("${aws.secret-manager.replatform-auth-secret}")
  String secretName;

  @Bean
  public AuthenticationEntryPoint customAuthEntryPoint() {
    return (request, response, authException) -> {
      response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
      response.setContentType("application/json");
      response
          .getWriter()
          .println(
              """
                {
                  "status": "Unauthorized",
                  "message": "Authentication credentials were missing or incorrect"
                }
            """);
    };
  }

  @Bean
  public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder(10);
  }

  @Bean
  public SecurityFilterChain securityFilterChain(
      HttpSecurity http, AuthenticationEntryPoint entryPoint) throws Exception {

    http.securityMatcher(
            "/v0/index", // POST /index
            "/v0/index/*/*", // DELETE /index/{environment}/{objectId}
            "/v0/recommender", // POST /recommender
            "/v0/recommender/*/*/*", // DELETE /recommender/{environment}/{objectId}
            "/v0/reindex-all", // POST /reindex-all
            "/v0/sitemap/data", // GET /sitemap/data
            "/v0/sitemap/generate" // POST /sitemap/generate
            )
        .authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
        .httpBasic(basic -> basic.authenticationEntryPoint(entryPoint))
        .csrf(csrf -> csrf.disable())
        .sessionManagement(sess -> sess.sessionCreationPolicy(SessionCreationPolicy.STATELESS));

    return http.build();
  }

  @Bean
  public UserDetailsService userDetailsService() {
    String username = awsSecretManager.getSecretValue(secretName, "username");
    String password = awsSecretManager.getSecretValue(secretName, "password");
    String encodedPassword = passwordEncoder().encode(password);
    UserDetails user =
        User.builder().username(username).password(encodedPassword).roles("USER").build();
    return new InMemoryUserDetailsManager(user);
  }
}
