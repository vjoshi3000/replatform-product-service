package com.tradeprint.product.service.constant;

import java.util.List;

public final class PPAGConstants {

  private PPAGConstants() {
    // prevent instantiation
  }

  public static final List<String> PPAG_KEYWORDS = List.of("age", "size", "male", "female");
  public static final String PPAG_PREFIX = "quantity_";
  public static final String PPAG_SUFFIX = "___lor";
  public static final String PPAG_ATTRIBUTE_NAME = "PPAG Size";
  public static final String PPAG_ATTRIBUTE_CATEGORY = "LOR";
  public static final String PPAG_ATTRIBUTE_TYPE = "Attributes Group";
  public static final String PPAG_GROUPED_ATTRIBUTE_CONTENT_TYPE = "groupedAttributes";
  public static final String PPAG_AUDIENCE_NAME_FIELD = "audienceName";
  public static final String PPAG_AUDIENCE_ALIAS_FIELD = "alias";
  public static final String PPAG_AUDIENCE_ATTRIBUTES_FIELD = "attributes";

  // Audience types
  public static final String AUDIENCE_KIDS = "Kids";
  public static final String AUDIENCE_MALE = "Male";
  public static final String AUDIENCE_FEMALE = "Female";
  public static final String AUDIENCE_UNISEX = "Unisex";
}
