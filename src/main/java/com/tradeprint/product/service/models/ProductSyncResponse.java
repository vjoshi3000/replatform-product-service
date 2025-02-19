package com.tradeprint.product.service.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductSyncResponse {
  private String message;
  private boolean isSuccessful;
  private String entryId;
}
