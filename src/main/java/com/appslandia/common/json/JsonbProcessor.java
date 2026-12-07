// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.json;

import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Type;

import com.appslandia.common.base.DestroyingException;
import com.appslandia.common.base.DestroyingSupport;
import com.appslandia.common.base.ValueMap;

import jakarta.json.bind.Jsonb;
import jakarta.json.bind.JsonbBuilder;
import jakarta.json.bind.JsonbConfig;
import jakarta.json.bind.JsonbException;
import jakarta.json.bind.config.BinaryDataStrategy;
import jakarta.json.bind.config.PropertyNamingStrategy;
import jakarta.json.bind.config.PropertyVisibilityStrategy;

/**
 *
 * @author Loc Ha
 *
 */
public class JsonbProcessor extends JsonProcessor implements DestroyingSupport {

  private Jsonb jsonb;
  private JsonbConfig config;

  @Override
  protected void init() throws Exception {
    if (config == null) {
      config = newConfig(true, false);
    }
    jsonb = JsonbBuilder.create(config);
  }

  @Override
  public void destroy() throws DestroyingException {
    if (jsonb != null) {
      try {
        jsonb.close();
      } catch (Exception ex) {
        throw new DestroyingException(ex.getMessage(), ex);
      }
    }
  }

  @Override
  protected void writeJson(Writer out, Object obj) throws JsonException {
    try {
      jsonb.toJson(obj, out);
    } catch (JsonbException ex) {
      throw new JsonException(ex);
    }
  }

  @Override
  protected <T> T readJson(Reader reader, Class<T> resultClass) throws JsonException {
    try {
      return jsonb.fromJson(reader, resultClass);
    } catch (JsonbException ex) {
      throw new JsonException(ex);
    }
  }

  @Override
  protected <T> T readJson(Reader reader, Type type) throws JsonException {
    try {
      return jsonb.fromJson(reader, type);
    } catch (JsonbException ex) {
      throw new JsonException(ex);
    }
  }

  public JsonbProcessor setConfig(JsonbConfig config) {
    assertNotInitialized();
    this.config = config;
    return this;
  }

  public static JsonbConfig newConfig(boolean serializeNulls, boolean prettyPrinting) {
    var config = new JsonbConfig();
    config.withNullValues(serializeNulls);
    config.withFormatting(prettyPrinting);
    config.withPropertyNamingStrategy(PropertyNamingStrategy.IDENTITY);
    config.withBinaryDataStrategy(BinaryDataStrategy.BYTE);

    config.withPropertyVisibilityStrategy(new PropertyVisibilityStrategy() {

      @Override
      public boolean isVisible(Field field) {
        if (field.getDeclaredAnnotation(JsonIgnore.class) != null) {
          return false;
        }
        return true;
      }

      @Override
      public boolean isVisible(Method method) {
        return false;
      }
    });

    // Adapter for ValueMap
    config.withAdapters(new JsonbMapAdapter<>(m -> new ValueMap(m)) {
    }.setNestedMapConverter(m -> new ValueMap(m)));
    return config;
  }
}
