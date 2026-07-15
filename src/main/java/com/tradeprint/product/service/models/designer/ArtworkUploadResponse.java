package com.tradeprint.product.service.models.designer;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response envelope of the designer upload-artwork endpoint. Mirrors the legacy Magnolia response
 * shapes (success, errorDetails, productPageUrl, status) with an additional machine-readable
 * errorCode.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(Include.NON_NULL)
public class ArtworkUploadResponse {

  private ArtworkDetails artworkDetails;

  private String errorCode;

  private String errorDetails;

  private String productPageUrl;

  private boolean success;

  private int status;
}
