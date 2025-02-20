package com.tradeprint.product.service.models;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import java.util.List;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Data
public class PimProduct {
  private String productId;
  private String name;
  private String description;
  private String version;
  private Owner owner;
  private List<Attribute> attributes;
  private String createdAt;
  private String createdBy;
  private String status;
  private List<ContextualStatus> contextualStatus;
  private Boolean current;

  @Data
  public static class Owner {
    private String accountId;
  }

  @Data
  public static class Attribute {
    private String type;
    private String key;
    private List<AttributeValue> values;
    private List<String> buckets;
    private String unitOfMeasure;
  }

  @JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
  @JsonSubTypes({
    @JsonSubTypes.Type(value = StringLiteralValue.class, name = "stringLiteral"),
    @JsonSubTypes.Type(value = NumberLiteralValue.class, name = "numberLiteral"),
    @JsonSubTypes.Type(value = RangeValue.class, name = "range")
  })
  @Data
  public abstract static class AttributeValue {
    private String type;
  }

  @Getter
  @Setter
  public static class StringLiteralValue extends AttributeValue {
    private String stringLiteral;
  }

  @Getter
  @Setter
  public static class NumberLiteralValue extends AttributeValue {
    private String numberLiteral;
  }

  @Getter
  @Setter
  public static class RangeValue extends AttributeValue {
    private Range range;
  }

  @Data
  public static class Range {
    private Double minimum;
    private Double maximum;
    private Double increment;
  }

  @Data
  public static class ContextualStatus {
    private Context context;
    private String status;
  }

  @Data
  public static class Context {
    @JsonProperty("Merchant")
    private String merchant;

    @JsonProperty("Country")
    private String country;
  }
}
