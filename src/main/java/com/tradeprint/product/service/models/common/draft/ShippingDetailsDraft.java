package com.tradeprint.product.service.models.common.draft;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "Represents shipping details draft")
public class ShippingDetailsDraft {

  @Schema(description = "Price of shipping")
  @Valid
  public PriceDraft price;

  @Schema(
      description = "Link to the ecommerce delivery option",
      example =
          "https://ecommerce-delivery-options.deliverability.cimpress.io/v1/ecommerceDeliveryGroups")
  @NotBlank(message = "'ecommerceDeliveryOptionLink' cannot be null or empty")
  public String ecommerceDeliveryOptionLink;

  @Schema(description = "Link for cart evaluation", example = "https://test.com")
  @NotBlank(message = "'cartEvaluationLink' cannot be null or empty")
  public String cartEvaluationLink;

  @Schema(description = "Expected delivery date", example = "2025-05-21T06:33:53.913Z")
  @NotBlank(message = "'expectedDeliveryDate' cannot be null or empty")
  @JsonFormat(pattern = "yyyy-MM-dd")
  @Pattern(regexp = "\\d{4}-\\d{2}-\\d{2}", message = "Date must be in the format yyyy-MM-dd")
  public String expectedDeliveryDate;
}
