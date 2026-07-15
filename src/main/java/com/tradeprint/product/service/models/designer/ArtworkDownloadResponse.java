package com.tradeprint.product.service.models.designer;

import lombok.AllArgsConstructor;
import lombok.Data;

/** Success response of the designer download-artwork endpoint. */
@Data
@AllArgsConstructor
public class ArtworkDownloadResponse {

  private String artworkUrl;

  private boolean success;
}
