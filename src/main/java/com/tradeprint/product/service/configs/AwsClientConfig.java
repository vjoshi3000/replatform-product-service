package com.tradeprint.product.service.configs;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.ProfileCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.sts.StsClient;
import software.amazon.awssdk.services.sts.auth.StsAssumeRoleCredentialsProvider;

/**
 * Singleton AWS SDK v2 clients for the designer artwork flow, plus a UTC clock so time-dependent
 * logic stays testable.
 *
 * <p>The artwork bucket and DynamoDB table live in the legacy account/region, not this service's
 * home account, so these clients take their region from {@link DesignerArtworkProperties} and their
 * credentials from (in priority order) an assumed cross-account role, a named local profile, or the
 * default provider chain. Other AWS clients in this service (e.g. Secrets Manager) are unaffected
 * and keep using the default chain in the home account.
 */
@Configuration
public class AwsClientConfig {

  private static final String DESIGNER_ROLE_SESSION_NAME = "product-service-designer";

  @Bean
  AwsCredentialsProvider designerArtworkCredentialsProvider(DesignerArtworkProperties properties) {
    if (StringUtils.hasText(properties.getAssumeRoleArn())) {
      return StsAssumeRoleCredentialsProvider.builder()
          .stsClient(StsClient.builder().region(designerRegion(properties)).build())
          .refreshRequest(
              request ->
                  request
                      .roleArn(properties.getAssumeRoleArn())
                      .roleSessionName(DESIGNER_ROLE_SESSION_NAME))
          .asyncCredentialUpdateEnabled(true)
          .build();
    }
    if (StringUtils.hasText(properties.getCredentialsProfile())) {
      return ProfileCredentialsProvider.create(properties.getCredentialsProfile());
    }
    return DefaultCredentialsProvider.create();
  }

  @Bean
  S3Client s3Client(
      DesignerArtworkProperties properties, AwsCredentialsProvider credentialsProvider) {
    return S3Client.builder()
        .region(designerRegion(properties))
        .credentialsProvider(credentialsProvider)
        .build();
  }

  @Bean
  S3Presigner s3Presigner(
      DesignerArtworkProperties properties, AwsCredentialsProvider credentialsProvider) {
    return S3Presigner.builder()
        .region(designerRegion(properties))
        .credentialsProvider(credentialsProvider)
        .build();
  }

  @Bean
  DynamoDbClient dynamoDbClient(
      DesignerArtworkProperties properties, AwsCredentialsProvider credentialsProvider) {
    return DynamoDbClient.builder()
        .region(designerRegion(properties))
        .credentialsProvider(credentialsProvider)
        .build();
  }

  @Bean
  Clock utcClock() {
    return Clock.systemUTC();
  }

  private static Region designerRegion(DesignerArtworkProperties properties) {
    return Region.of(properties.getRegion());
  }
}
