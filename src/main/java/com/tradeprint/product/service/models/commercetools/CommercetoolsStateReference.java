package com.tradeprint.product.service.models.commercetools;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommercetoolsStateReference {
  @JsonProperty("typeId")
  private final String typeId = "state";

  @JsonProperty("id")
  private String id;

  @JsonProperty("obj")
  private State state;

  @Data
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class State {
    @JsonProperty("id")
    private String id;

    @JsonProperty("version")
    private Long version;

    @JsonProperty("key")
    private String key;

    @JsonProperty("type")
    private StateType type;

    @JsonProperty("name")
    private Map<String, String> name; // locale -> localized name

    @JsonProperty("description")
    private Map<String, String> description; // locale -> localized description

    @JsonProperty("initial")
    private Boolean initial;

    @JsonProperty("builtIn")
    private Boolean builtIn;

    @JsonProperty("createdAt")
    private ZonedDateTime createdAt;

    @JsonProperty("lastModifiedAt")
    private ZonedDateTime lastModifiedAt;

    @JsonProperty("transitions")
    private List<CommercetoolsStateReference> transitions;

    public enum StateType {
      @JsonProperty("OrderState")
      OrderState,
      @JsonProperty("LineItemState")
      LineItemState,
      @JsonProperty("ProductState")
      ProductState,
      @JsonProperty("ReviewState")
      ReviewState,
      @JsonProperty("PaymentState")
      PaymentState
    }

    // Helper method for creating minimal State
    public static State of(String key, StateType type) {
      return State.builder().key(key).type(type).initial(false).build();
    }
  }
}
