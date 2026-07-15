package com.tradeprint.product.service.configs;

import java.util.ArrayList;
import java.util.List;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Configuration for the designer artwork endpoints: S3 bucket layout, DynamoDB table, business
 * expiry windows and proof-PDF fetch guardrails.
 */
@Data
@Component
@ConfigurationProperties(prefix = "designer.artwork")
public class DesignerArtworkProperties {

  private String bucket;
  private String region;
  private String assumeRoleArn;
  private String credentialsProfile;
  private String environment;
  private String dynamoTable;
  private int expiryDays;
  private int ttlDays;
  private int presignMinutes;
  private List<String> allowedProofHosts = new ArrayList<>();
}
