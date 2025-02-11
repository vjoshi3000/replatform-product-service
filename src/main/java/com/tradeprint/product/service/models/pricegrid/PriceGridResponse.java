package com.tradeprint.product.service.models.pricegrid;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@Schema(
    description =
        "Response structure for Price Grid, including Currency ,Price breakdown per service and Error per service.")
public class PriceGridResponse {

  @Schema(description = "Currency code used for the pricing", example = "GBP")
  private String currency;

  @Schema(description = "List of pricing details per service type")
  private List<PricePerService> pricePerService;

  @Schema(description = "List of Errors per Quantity")
  private List<ErrorPerQuantity> errors;

  @Data
  @Builder
  @Schema(description = "Pricing details for a specific delivery service option.")
  public static class PricePerService {

    @Schema(description = "Details of the service, including ID and name.")
    private ServiceInfo service;

    @Schema(description = "List of price details for different quantities offered by the service.")
    private List<PricePerQuantity> pricePerQuantity;
  }

  @Data
  @Builder
  @JsonInclude(JsonInclude.Include.NON_NULL)
  @Schema(description = "Price information for a specific quantity of the product.")
  public static class PricePerQuantity {

    @Schema(description = "Quantity for which the price is quoted", example = "500")
    private int quantity;

    @Schema(description = "Detailed price information for the specified quantity")
    private DetailedPrice price;

    @Schema(
        description = "The Expected Delivery date associated with the Quantity and Service.",
        example = "2025-02-18")
    private String expectedDeliveryDate;

    @Schema(description = "Optional error information.")
    private String error;
  }

  @Data
  @Builder
  @Schema(description = "Service details including unique ID and name.")
  public static class ServiceInfo {

    @Schema(
        description = "Unique identifier for the service",
        example = "984ca2ca-c425-4901-8b87-287914142174")
    private String id;

    @Schema(description = "Name of the service", example = "Express")
    private String name;
  }

  @Builder
  @Data
  public static class ErrorPerQuantity {
    @Schema(description = "Quantity for which the price is quoted", example = "500")
    private int quantity;

    @Schema(description = "Optional error information.")
    private String error;
  }
}
