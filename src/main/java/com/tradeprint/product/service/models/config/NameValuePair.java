package com.tradeprint.product.service.models.config;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Defines map class for configuration. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class NameValuePair {
  private String name;
  private String value;
}
