package com.tradeprint.product.service.models.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
public class ProductConfiguration {

  @JsonProperty("_embedded")
  private EmbeddedConfiguration embedded;

  @Getter
  @Setter
  @JsonIgnoreProperties(ignoreUnknown = true)
  public static class EmbeddedConfiguration {
    private Configuration configuration;
  }

  @Getter
  @Setter
  @JsonIgnoreProperties(ignoreUnknown = true)
  public static class Configuration {
    private String uri;
    private String productId;
    private Integer version;
    private Map<String, String> selections;

    @JsonProperty("version")
    public void setVersion(String version) {
      this.version = version != null ? Integer.parseInt(version) : null;
    }
  }
}
