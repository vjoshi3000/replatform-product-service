package com.tradeprint.product.service.models.contentful;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class LocalizedValue<T> {
  @JsonProperty("en-GB")
  private T value;

  public LocalizedValue(T value) {
    this.value = value;
  }
}
