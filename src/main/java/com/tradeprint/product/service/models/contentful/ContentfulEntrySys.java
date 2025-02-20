package com.tradeprint.product.service.models.contentful;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class ContentfulEntrySys {
  private String id;
  private Integer version;
  private ContentfulContentType contentType;
}
