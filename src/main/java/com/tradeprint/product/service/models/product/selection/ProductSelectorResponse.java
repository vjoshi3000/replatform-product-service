package com.tradeprint.product.service.models.product.selection;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ProductSelectorResponse {
  // TODO: Please Ignore this file. This will soon be deprecated as FE will no longer use this
  // Endpoint.

  private String state;
  private List<Attribute> attributes;
  private List<RemainingOption> remainingOptions;

  @Data
  @NoArgsConstructor
  @AllArgsConstructor
  @JsonInclude(JsonInclude.Include.NON_NULL)
  public static class Attribute {

    private String key;
    private String resolvedValue;
    private String resolutionStrategy;
  }

  @Data
  @NoArgsConstructor
  @AllArgsConstructor
  @JsonInclude(JsonInclude.Include.NON_NULL)
  public static class RemainingOption {

    private String key;
    private List<OptionValue> values;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class OptionValue {

      private String type;
      private String stringLiteral;
      private String numberLiteral;
      private Range range;

      @Data
      @NoArgsConstructor
      @AllArgsConstructor
      @JsonInclude(JsonInclude.Include.NON_NULL)
      public static class Range {

        private String minimum;
        private String maximum;
        private String increment;
      }
    }
  }
}
