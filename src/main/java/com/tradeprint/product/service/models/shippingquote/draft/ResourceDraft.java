package com.tradeprint.product.service.models.shippingquote.draft;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResourceDraft {
  private String resourceId;
  private String resourceType;
  private Integer resourceVersion;
}
