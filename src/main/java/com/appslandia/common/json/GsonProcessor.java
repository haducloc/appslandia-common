// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.json;

import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.OffsetTime;

import com.appslandia.common.base.ValueMap;
import com.google.gson.ExclusionStrategy;
import com.google.gson.FieldAttributes;
import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonIOException;
import com.google.gson.JsonSyntaxException;
import com.google.gson.Strictness;
import com.google.gson.ToNumberPolicy;

/**
 *
 * @author Loc Ha
 *
 */
public class GsonProcessor extends JsonProcessor {

  private Gson gson;
  private GsonBuilder builder;

  @Override
  protected void init() throws Exception {
    if (builder == null) {
      builder = newBuilder(true, false);
    }
    gson = builder.create();
  }

  @Override
  protected void writeJson(Writer out, Object obj) throws JsonException {
    try {
      gson.toJson(obj, out);
    } catch (JsonIOException ex) {
      throw new JsonException(ex);
    }
  }

  @Override
  protected <T> T readJson(Reader reader, Class<T> resultClass) throws JsonException {
    try {
      return gson.fromJson(reader, resultClass);
    } catch (JsonSyntaxException | JsonIOException ex) {
      throw new JsonException(ex);
    }
  }

  @Override
  protected <T> T readJson(Reader reader, Type type) throws JsonException {
    try {
      return gson.fromJson(reader, type);
    } catch (JsonSyntaxException | JsonIOException ex) {
      throw new JsonException(ex);
    }
  }

  public GsonProcessor setBuilder(GsonBuilder builder) {
    assertNotInitialized();
    this.builder = builder;
    return this;
  }

  public static GsonBuilder newBuilder(boolean serializeNulls, boolean prettyPrinting) {
    var builder = new GsonBuilder();

    if (serializeNulls) {
      builder.serializeNulls();
    }

    if (prettyPrinting) {
      builder.setPrettyPrinting();
    }

    builder.setObjectToNumberStrategy(ToNumberPolicy.BIG_DECIMAL);
    builder.setFieldNamingStrategy(FieldNamingPolicy.IDENTITY);

    builder.setExclusionStrategies(new ExclusionStrategy() {

      @Override
      public boolean shouldSkipField(FieldAttributes attrs) {
        return attrs.getAnnotation(JsonIgnore.class) != null;
      }

      @Override
      public boolean shouldSkipClass(Class<?> clazz) {
        return false;
      }
    });

    builder.setStrictness(Strictness.STRICT);

    // Java8 Date/Time
    builder.registerTypeAdapter(LocalDate.class, new GsonLocalDateSerializer());
    builder.registerTypeAdapter(LocalTime.class, new GsonLocalTimeSerializer());
    builder.registerTypeAdapter(LocalDateTime.class, new GsonLocalDateTimeSerializer());

    builder.registerTypeAdapter(OffsetDateTime.class, new GsonOffsetDateTimeSerializer());
    builder.registerTypeAdapter(OffsetTime.class, new GsonOffsetTimeSerializer());

    // Adapter for ValueMap
    builder.registerTypeAdapter(ValueMap.class,
        new GsonMapAdapter<>(m -> new ValueMap(m)).setNestedMapConverter(m -> new ValueMap(m)));

    return builder;
  }
}
