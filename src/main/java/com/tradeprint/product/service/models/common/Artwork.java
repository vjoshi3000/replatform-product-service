package com.tradeprint.product.service.models.common;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.tradeprint.product.service.models.interfaces.CoreArtwork;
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
@Schema(description = "Represents artwork details")
public class Artwork implements CoreArtwork {

  @Schema(description = "Source of the document", example = "http://example.com/docref")
  private String documentSource;

  public Artwork(CoreArtwork artwork) {
    if (artwork == null) return;
    this.documentSource = artwork.getDocumentSource();
  }
}
