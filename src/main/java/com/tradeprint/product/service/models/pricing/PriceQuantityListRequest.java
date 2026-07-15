package com.tradeprint.product.service.models.pricing;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.tradeprint.product.service.models.config.NameValuePair;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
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
  @NotEmpty private List<NameValuePair> variableAttributes;
  @NotBlank private String productId;
  private PriceQuantityListAddress address;
  private Instant requestTime;
  private String productKey;
  private String customerId;
  @NotNull private List<Integer> quantityList;
  private String customerGroupId;
  private Boolean fuzzyQuantities;

  @JsonProperty("fulfillmentlocationid")
  private String fulfillmentLocationId;

  private String variantKey;

  @NotEmpty private Map<String, String> costModelAttributeValues;
}
