package com.tradeprint.product.service.models;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import lombok.Data;
import java.util.List;

@Data
public class Product {
  private String productId;
  private String name;
  private String description;
  private Integer version;
  private Owner owner;
  private List<Attribute> attributes;
  private String createdAt;
  private String createdBy;
  private String status;
  private List<ContextualStatus> contextualStatus;
  private Boolean current;
}

@Data
class Owner {
   private String accountId;
}

@Data
class Attribute {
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
abstract class AttributeValue {
  private String type;
}

@Data
class StringLiteralValue extends AttributeValue {
  private String stringLiteral;
}

@Data
class NumberLiteralValue extends AttributeValue {
  private String numberLiteral;
}

@Data
class RangeValue extends AttributeValue {
  private Range range;
}

@Data
class Range {
  private Double minimum;
  private Double maximum;
  private Double increment;
}

@Data
class ContextualStatus {
  private Context context;
  private String status;
}

@Data
class Context {
  @JsonProperty("Merchant")
  private String merchant;

  @JsonProperty("Country")
  private String country;
}