package com.tradeprint.product.service.models.serializer;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.ser.std.StdSerializer;
import com.tradeprint.product.service.models.commercetools.Category;
import java.io.IOException;
import java.util.Locale;

public class CategoryArraySerializer extends StdSerializer<Category[]> {

  private static final String CATEGORY = "Category";

  public CategoryArraySerializer() {
    super(Category[].class);
  }

  @Override
  public void serialize(
      final Category[] categories,
      final JsonGenerator jsonGenerator,
      final SerializerProvider serializerProvider)
      throws IOException {
    int i = 1;

    // Start a new object for each Category
    jsonGenerator.writeStartObject();

    // Serialize each item in the custom array
    for (Category category : categories) {
      // write value
      jsonGenerator.writeStringField(
          CATEGORY + i++, category.getLocaleName(Locale.ENGLISH.getLanguage()));
    }

    // End the object
    jsonGenerator.writeEndObject();
  }
}
