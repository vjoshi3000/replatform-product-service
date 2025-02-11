package com.tradeprint.product.service.exceptions;

import java.io.Serializable;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Represents additional details related to an exception or error. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Details implements Serializable {
  private String serviceName;
  private List<String> errors;
}
