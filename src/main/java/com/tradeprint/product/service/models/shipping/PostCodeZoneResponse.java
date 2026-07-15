package com.tradeprint.product.service.models.shipping;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PostCodeZoneResponse {
  private String message;
  private String status;
  private String zone;
}
