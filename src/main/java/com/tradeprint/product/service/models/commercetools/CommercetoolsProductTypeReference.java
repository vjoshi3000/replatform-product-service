package com.tradeprint.product.service.models.commercetools;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.Value;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CommercetoolsProductTypeReference {
  @JsonProperty("id")
  private String id;

  @JsonProperty("typeId")
  private final String typeId = "product-type";

  @JsonProperty("obj")
  private ProductType obj;

  @Data
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class ProductType {
    @JsonProperty("id")
    private String id;

    @JsonProperty("version")
    private Long version;

    @JsonProperty("key")
    private String key;

    @JsonProperty("name")
    private String name;

    @JsonProperty("description")
    private String description;

    @JsonProperty("attributes")
    private List<AttributeDefinition> attributes;

    @JsonProperty("createdAt")
    private ZonedDateTime createdAt;

    @JsonProperty("lastModifiedAt")
    private ZonedDateTime lastModifiedAt;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class AttributeDefinition {
      @JsonProperty("type")
      private AttributeType type;

      @JsonProperty("name")
      private String name;

      @JsonProperty("label")
      private Map<String, String> label;

      @JsonProperty("isRequired")
      private Boolean isRequired;

      @JsonProperty("attributeConstraint")
      private AttributeConstraint attributeConstraint;

      @JsonProperty("inputTip")
      private Map<String, String> inputTip; // locale -> text mapping

      @JsonProperty("inputHint")
      private TextInputHint inputHint;

      @JsonProperty("isSearchable")
      private Boolean isSearchable;

      @JsonTypeInfo(
          use = JsonTypeInfo.Id.NAME,
          include = JsonTypeInfo.As.EXISTING_PROPERTY,
          property = "name",
          visible = true)
      @JsonSubTypes({
        @JsonSubTypes.Type(value = AttributeBooleanType.class, name = "boolean"),
        @JsonSubTypes.Type(value = AttributeTextType.class, name = "text"),
        @JsonSubTypes.Type(value = AttributeLocalizedTextType.class, name = "ltext"),
        @JsonSubTypes.Type(value = AttributeEnumType.class, name = "enum"),
        @JsonSubTypes.Type(value = AttributeLocalizedEnumType.class, name = "lenum"),
        @JsonSubTypes.Type(value = AttributeNumberType.class, name = "number"),
        @JsonSubTypes.Type(value = AttributeMoneyType.class, name = "money"),
        @JsonSubTypes.Type(value = AttributeDateType.class, name = "date"),
        @JsonSubTypes.Type(value = AttributeTimeType.class, name = "time"),
        @JsonSubTypes.Type(value = AttributeDateTimeType.class, name = "datetime"),
        @JsonSubTypes.Type(value = AttributeReferenceType.class, name = "reference"),
        @JsonSubTypes.Type(value = AttributeSetType.class, name = "set"),
        @JsonSubTypes.Type(value = AttributeNestedType.class, name = "nested")
      })
      public interface AttributeType {
        String getName();
      }

      @Value
      @JsonInclude(JsonInclude.Include.NON_NULL)
      public static class AttributeBooleanType implements AttributeType {
        @JsonProperty("name")
        String name = "boolean";
      }

      @Value
      @JsonInclude(JsonInclude.Include.NON_NULL)
      public static class AttributeTextType implements AttributeType {
        @JsonProperty("name")
        String name = "text";
      }

      @Data
      @JsonInclude(JsonInclude.Include.NON_NULL)
      public static class AttributeLocalizedTextType implements AttributeType {
        @JsonProperty("name")
        String name = "ltext";
      }

      @Data
      @JsonInclude(JsonInclude.Include.NON_NULL)
      public static class AttributeEnumType implements AttributeType {
        @JsonProperty("name")
        String name = "enum";

        @JsonProperty("values")
        List<PlainEnumValue> values;

        @Data
        @Builder
        public static class PlainEnumValue {
          @JsonProperty("key")
          String key;

          @JsonProperty("label")
          String label;
        }
      }

      @Data
      @JsonInclude(JsonInclude.Include.NON_NULL)
      public static class AttributeLocalizedEnumType implements AttributeType {
        @JsonProperty("name")
        String name = "lenum";

        @JsonProperty("values")
        List<LocalizedEnumValue> values;

        @Data
        @Builder
        public static class LocalizedEnumValue {
          @JsonProperty("key")
          String key;

          @JsonProperty("label")
          Map<String, String> label;
        }
      }

      @Data
      @JsonInclude(JsonInclude.Include.NON_NULL)
      public static class AttributeNumberType implements AttributeType {
        @JsonProperty("name")
        String name = "number";

        @JsonProperty("subType")
        String subType;
      }

      @Data
      @JsonInclude(JsonInclude.Include.NON_NULL)
      public static class AttributeMoneyType implements AttributeType {
        @JsonProperty("name")
        String name = "money";

        @JsonProperty("subType")
        String subType;
      }

      @Data
      @JsonInclude(JsonInclude.Include.NON_NULL)
      public static class AttributeDateType implements AttributeType {
        @JsonProperty("name")
        String name = "date";

        @JsonProperty("subType")
        String subType;
      }

      @Data
      @JsonInclude(JsonInclude.Include.NON_NULL)
      public static class AttributeTimeType implements AttributeType {
        @JsonProperty("name")
        String name = "time";

        @JsonProperty("subType")
        String subType;
      }

      @Data
      @JsonInclude(JsonInclude.Include.NON_NULL)
      public static class AttributeDateTimeType implements AttributeType {
        @JsonProperty("name")
        String name = "datetime";

        @JsonProperty("subType")
        String subType;
      }

      @Data
      @JsonInclude(JsonInclude.Include.NON_NULL)
      public static class AttributeReferenceType implements AttributeType {
        @JsonProperty("name")
        String name = "reference";

        @JsonProperty("referenceTypeId")
        String referenceTypeId;
      }

      @Data
      @JsonInclude(JsonInclude.Include.NON_NULL)
      public static class AttributeSetType implements AttributeType {
        @JsonProperty("name")
        String name = "set";

        @JsonProperty("elementType")
        AttributeType elementType;
      }

      @Data
      @JsonInclude(JsonInclude.Include.NON_NULL)
      public static class AttributeNestedType implements AttributeType {
        @JsonProperty("name")
        String name = "nested";

        @JsonProperty("typeReference")
        private CommercetoolsProductTypeReference typeReference;
      }

      public enum AttributeConstraint {
        @JsonProperty("None")
        None,
        @JsonProperty("Unique")
        Unique,
        @JsonProperty("Combination")
        Combination,
        @JsonProperty("SameForAll")
        SameForAll
      }

      public enum TextInputHint {
        @JsonProperty("SingleLine")
        SingleLine,
        @JsonProperty("MultiLine")
        MultiLine
      }
    }
  }
}
