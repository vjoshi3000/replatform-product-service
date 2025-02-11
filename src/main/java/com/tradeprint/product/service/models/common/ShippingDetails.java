package com.tradeprint.product.service.models.common;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.tradeprint.product.service.models.interfaces.CoreShippingDetails;
import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Represents shipping details")
public class ShippingDetails implements CoreShippingDetails {

  @Schema(description = "Selling Price of shipping", implementation = Price.class)
  private Price price;

  @Schema(description = "Listing Price of shipping", implementation = Price.class)
  private Price listPrice;

  @Schema(
      description = "Link to the ecommerce delivery option",
      example =
          "https://ecommerce-delivery-options.deliverability.cimpress.io/v1/ecommerceDeliveryGroups")
  private String ecommerceDeliveryOptionLink;

  @Schema(description = "Link for cart evaluation", example = "https://test.com")
  private String cartEvaluationLink;

  @Schema(description = "Expected delivery date", example = "2025-05-21T06:33:53.913Z")
  private String expectedDeliveryDate;

  @Hidden
  @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
  private String ecommerceDeliveryOptionId;
}
