package com.tradeprint.product.service.models;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

// A helper class to represent a localized value.
@Data
@NoArgsConstructor // <- Add this
public class LocalizedValue<T> {
  @JsonProperty("en-GB")
  private T value;

  public LocalizedValue(T value) {
    this.value = value;
  }
}
