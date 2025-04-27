package com.tradeprint.product.service.models.commercetools;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import java.time.ZonedDateTime;
import java.util.ArrayList;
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
public class CommercetoolsProductCatalogData {
  @JsonProperty("published")
  private Boolean published;

  @JsonProperty("current")
  private ProductData current;

  @JsonProperty("staged")
  private ProductData staged;

  @JsonProperty("hasStagedChanges")
  private Boolean hasStagedChanges;

  @Data
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class ProductData {
    @JsonProperty("name")
    private Map<String, String> name;

    @JsonProperty("categories")
    private List<CategoryReference> categories;

    @JsonProperty("categoryOrderHints")
    private Map<String, String> categoryOrderHints;

    @JsonProperty("description")
    private Map<String, String> description;

    @JsonProperty("slug")
    private Map<String, String> slug;

    @JsonProperty("metaTitle")
    private Map<String, String> metaTitle;

    @JsonProperty("metaDescription")
    private Map<String, String> metaDescription;

    @JsonProperty("metaKeywords")
    private Map<String, String> metaKeywords;

    @JsonProperty("masterVariant")
    private ProductVariant masterVariant;

    @JsonProperty("variants")
    private List<ProductVariant> variants;

    @JsonProperty("searchKeywords")
    private SearchKeywords searchKeywords;

    public List<ProductVariant> getAllVariants() {
      final List<ProductVariant> nonMasterVariants = getVariants();
      int size = 0;
      if (nonMasterVariants != null) {
        size = nonMasterVariants.size();
      }
      final List<ProductVariant> result = new ArrayList<>(1 + size);
      result.add(getMasterVariant());
      if (nonMasterVariants != null) {
        result.addAll(nonMasterVariants);
      }
      return result;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProductVariant {
      @JsonProperty("id")
      private Integer id;

      @JsonProperty("key")
      private String key;

      @JsonProperty("sku")
      private String sku;

      @JsonProperty("prices")
      private List<Price> prices;

      @JsonProperty("attributes")
      private List<Attribute> attributes;

      @JsonProperty("price")
      private Price price;

      @JsonProperty("images")
      private List<Image> images;

      @JsonProperty("assets")
      private List<Asset> assets;

      @JsonProperty("availability")
      private ProductVariantAvailability availability;

      @JsonProperty("isMatchingVariant")
      private Boolean isMatchingVariant;

      @JsonProperty("scopedPrice")
      private ScopedPrice scopedPrice;

      @JsonProperty("scopedPriceDiscounted")
      private Boolean scopedPriceDiscounted;

      @Data
      @Builder
      @NoArgsConstructor
      @AllArgsConstructor
      public static class Price {
        @JsonProperty("id")
        private String id;

        @JsonProperty("value")
        private CommercetoolsMoney value;

        @JsonProperty("country")
        private String country;

        @JsonProperty("customerGroup")
        private CommercetoolsCustomerGroupReference customerGroup;

        @JsonProperty("channel")
        private ChannelReference channel;

        @JsonProperty("validFrom")
        private ZonedDateTime validFrom;

        @JsonProperty("validUntil")
        private ZonedDateTime validUntil;

        @JsonProperty("discountedPrice")
        private DiscountedPrice discountedPrice;

        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        public static class ChannelReference {
          @JsonProperty("typeId")
          @Builder.Default
          private String typeId = "channel";

          @JsonProperty("id")
          private String id;

          @JsonProperty("obj")
          private Object obj;
        }
      }

      @Data
      @Builder
      @NoArgsConstructor
      @AllArgsConstructor
      public static class Image {
        @JsonProperty("url")
        private String url;

        @JsonProperty("dimensions")
        private Dimensions dimensions;

        @JsonProperty("label")
        private String label;

        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        public static class Dimensions {
          @JsonProperty("w")
          private Integer width;

          @JsonProperty("h")
          private Integer height;
        }
      }

      @Data
      @Builder
      @NoArgsConstructor
      @AllArgsConstructor
      public static class ProductVariantAvailability {

        @JsonProperty("isOnStock")
        private Boolean isOnStock;

        @JsonProperty("restockableInDays")
        private Integer restockableInDays;

        @JsonProperty("availableQuantity")
        private Long availableQuantity;

        @JsonProperty("channels")
        private ProductVariantChannelAvailabilityMap channels;

        @JsonProperty("availability")
        private ProductVariantChannelAvailability availability;

        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        public static class ProductVariantChannelAvailability {
          @JsonProperty("isOnStock")
          private Boolean isOnStock;

          @JsonProperty("restockableInDays")
          private Integer restockableInDays;

          @JsonProperty("availableQuantity")
          private Long availableQuantity;

          @JsonProperty("version")
          private Long version;

          @JsonProperty("id")
          private String id;
        }

        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        public static class ProductVariantChannelAvailabilityMap {
          private Map<String, ProductVariantChannelAvailability> additionalProperties;
        }
      }

      @Data
      @Builder
      @NoArgsConstructor
      @AllArgsConstructor
      @JsonInclude(JsonInclude.Include.NON_NULL)
      public static class ScopedPrice {

        @JsonProperty("id")
        private String id;

        @JsonProperty("value")
        private CommercetoolsMoney value;

        @JsonProperty("currentValue")
        private CommercetoolsMoney currentValue;

        @JsonProperty("country")
        private String country;

        @JsonProperty("customerGroup")
        private CommercetoolsCustomerGroupReference customerGroup;

        @JsonProperty("channel")
        private ChannelReference channel;

        @JsonProperty("validFrom")
        private ZonedDateTime validFrom;

        @JsonProperty("validUntil")
        private ZonedDateTime validUntil;

        @JsonProperty("discounted")
        private DiscountedPrice discounted;

        @JsonProperty("custom")
        private CustomFields custom;

        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        public static class ChannelReference {
          @JsonProperty("typeId")
          private final String typeId = "channel";

          @JsonProperty("id")
          private String id;

          @JsonProperty("obj")
          private Object obj;
        }

        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        public static class CustomFields {
          @JsonProperty("type")
          private TypeReference type;

          @JsonProperty("fields")
          private Map<String, Object> fields;

          @Data
          @Builder
          @NoArgsConstructor
          @AllArgsConstructor
          public static class TypeReference {
            @JsonProperty("typeId")
            private final String typeId = "type";

            @JsonProperty("id")
            private String id;
          }
        }
      }

      @Data
      @Builder
      @NoArgsConstructor
      @AllArgsConstructor
      public static class Attribute {

        @JsonProperty("selectable")
        private String selectable;

        @JsonProperty("name")
        private String name;

        @JsonProperty("variable")
        private String variable;

        @JsonProperty("label")
        private Object label;

        @JsonProperty("type")
        private String type;

        @JsonProperty("value")
        private Object value;

        @JsonProperty("derived")
        private String derived;

        @JsonProperty("required")
        private String required;
      }

      @Data
      @Builder
      @NoArgsConstructor
      @AllArgsConstructor
      public static class Asset {
        @JsonProperty("id")
        private String id;

        @JsonProperty("sources")
        private List<AssetSource> sources;

        @JsonProperty("name")
        private Map<String, String> name;

        @JsonProperty("description")
        private Map<String, String> description;

        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        public static class AssetSource {
          @JsonProperty("uri")
          private String uri;

          @JsonProperty("key")
          private String key;
        }
      }
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SearchKeywords {
      private Map<String, List<SearchKeyword>> values;

      @Data
      @Builder
      @NoArgsConstructor
      @AllArgsConstructor
      public static class SearchKeyword {
        @JsonProperty("text")
        private String text;

        @JsonProperty("suggestTokenizer")
        private SuggestTokenizer suggestTokenizer;

        @JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
        @JsonSubTypes({
          @JsonSubTypes.Type(value = WhitespaceTokenizer.class, name = "whitespace"),
          @JsonSubTypes.Type(value = CustomTokenizer.class, name = "custom")
        })
        public interface SuggestTokenizer {}

        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        public static class WhitespaceTokenizer implements SuggestTokenizer {
          @JsonProperty("type")
          @Builder.Default
          private String type = "whitespace";
        }

        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        public static class CustomTokenizer implements SuggestTokenizer {
          @JsonProperty("type")
          @Builder.Default
          private String type = "custom";

          @JsonProperty("inputs")
          private List<String> inputs;
        }
      }
    }
  }

  @Data
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class DiscountedPrice {
    @JsonProperty("value")
    private CommercetoolsMoney value;

    @JsonProperty("discount")
    private ProductDiscountReference discount;
  }

  @Data
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class ProductDiscountReference {
    @JsonProperty("typeId")
    private final String typeId = "product-discount";

    @JsonProperty("id")
    private String id;

    @JsonProperty("obj")
    private Object obj;
  }
}
