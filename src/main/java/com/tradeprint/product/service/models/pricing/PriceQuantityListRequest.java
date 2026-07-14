package com.tradeprint.product.service.models.pricing;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.tradeprint.product.service.models.config.NameValuePair;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class PriceQuantityListRequest {

  @NotBlank private String currency;
  private List<NameValuePair> variableAttributes;
  private String productId;
  private PriceQuantityListAddress address;
  private Instant requestTime;
  private String productKey;
  private String customerId;
  private List<Integer> quantityList;
  private String customerGroupId;
  private Boolean fuzzyQuantities;

  @JsonProperty("fulfillmentlocationid")
  private String fulfillmentLocationId;

  private String variantKey;
  private Map<String, String> costModelAttributeValues;
}
