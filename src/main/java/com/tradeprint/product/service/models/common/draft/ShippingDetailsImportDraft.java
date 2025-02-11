package com.tradeprint.product.service.models.common.draft;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.Date;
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
public class ShippingDetailsImportDraft {

  @Schema(description = "Price of shipping", requiredMode = Schema.RequiredMode.REQUIRED)
  @NotNull(message = "price is required in ShippingDetailsImportDraft")
  @Valid
  public PriceDraft price;

  @Schema(description = "Link to the ecommerce delivery option")
  public String ecommerceDeliveryOptionLink;

  @Schema(description = "Link for cart evaluation")
  public String cartEvaluationLink;

  @Schema(description = "Expected delivery date", requiredMode = Schema.RequiredMode.REQUIRED)
  @JsonFormat(pattern = "yyyy-MM-dd")
  @NotNull(message = "expectedDeliveryDate is required in ShippingDetailsImportDraft")
  public Date expectedDeliveryDate;
}
