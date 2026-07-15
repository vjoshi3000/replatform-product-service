package com.tradeprint.product.service.models.designer;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request payload for the designer upload-artwork endpoint. The artworkId is extracted client-side
 * from the PDF custom metadata that download-artwork stamped into the file.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ArtworkUploadRequest {

  @NotBlank private String productId;

  @NotBlank private String artworkId;

  @NotEmpty private Map<String, String> userSelection;
}
