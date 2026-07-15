package com.tradeprint.product.service.models.designer;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Stored artwork details returned on a successful upload-artwork validation. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ArtworkDetails {

  private String artworkId;

  private String productId;

  private String productPageUrl;

  private String docRefUrl;

  @JsonProperty("proofPDFURL")
  private String proofPdfUrl;

  private Map<String, String> userSelection;
}
