package com.tradeprint.product.service.models.designer;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request payload for the designer download-artwork endpoint. Carries the design context recorded
 * against the generated artworkId so the design can later be validated and restored on re-upload.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ArtworkDownloadRequest {

  @NotBlank private String productId;
  @NotBlank private String productPageUrl;
  @NotBlank private String docRefUrl;

  @NotBlank
  @JsonProperty("proofPDFURL")
  private String proofPdfUrl;

  @NotEmpty private Map<String, String> userSelection;
}
