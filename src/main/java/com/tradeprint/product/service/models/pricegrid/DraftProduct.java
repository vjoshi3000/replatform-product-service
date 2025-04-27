package com.tradeprint.product.service.models.pricegrid;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.validator.constraints.UniqueElements;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class DraftProduct {

  @Pattern(
      regexp = "^PRD-[A-Za-z0-9]+$",
      message = "Product key must start with 'PRD-' followed by alphanumeric characters")
  @NotBlank
  @Schema(
      description =
          "Unique product key that begins with 'PRD-' followed by alphanumeric characters",
      example = "PRD-8BZ0Y8UPK")
  private String key;

  @Positive(message = "Version must be a positive integer if provided")
  @Builder.Default
  @Schema(
      description = "Optional version of the product, defaults to 1 if not provided",
      example = "1")
  private Integer version = 1; // Default value

  @NotNull
  @Size(min = 1, message = "Selections must contain at least one item")
  @Schema(
      description =
          "Product selections containing various options such as format, design count, fastener count, etc.",
      example =
          "{\n"
              + "  \"Format\": \"(1500x500)\",\n"
              + "  \"DesignCount\": 1,\n"
              + "  \"FastenerCount\": 8,\n"
              + "  \"FinishingLocation\": \"All of Perimeter\",\n"
              + "  \"BannerFinishing\": \"Metal Grommets With Perimetric Reinforcement\",\n"
              + "  \"CustomHeight\": 500,\n"
              + "  \"CustomWidth\": 1500,\n"
              + "  \"PrintColor\": \"4/0 - CMYK\",\n"
              + "  \"Substrate\": \"260gsm Mesh\",\n"
              + "  \"FastenerCountMaximum\": 8\n"
              + "}")
  private Map<String, Object> selections;

  @NotNull
  @Size(min = 1, message = "At least one quantity must be specified")
  @UniqueElements(
      message = "Quantities must be unique, duplicates are not allowed") // Enforce unique values
  @Schema(
      description = "List of unique quantities for the product, each must be a positive integer",
      example = "[400, 500, 600]")
  private List<@Positive(message = "Each quantity must be a positive integer") Integer> quantities;
}
