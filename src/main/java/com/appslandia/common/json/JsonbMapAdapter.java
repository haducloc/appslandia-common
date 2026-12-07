// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.json;

import java.lang.reflect.Array;
import java.time.temporal.TemporalAccessor;
import java.time.temporal.TemporalAmount;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

import com.appslandia.common.utils.ObjectUtils;

import jakarta.json.Json;
import jakarta.json.JsonObject;
import jakarta.json.JsonValue;
import jakarta.json.bind.adapter.JsonbAdapter;

/**
 *
 * @author Loc Ha
 *
 */
public abstract class JsonbMapAdapter<T extends Map<String, Object>> implements JsonbAdapter<T, JsonObject> {

  final JsonValueParser jsonValueParser = new JsonValueParser().setJsonValueConverter(JsonbJsonValueConverter.INSTANCE);

  public JsonbMapAdapter(Function<Map<String, Object>, T> rootConverter) {
    jsonValueParser.setRootConverter(ObjectUtils.cast(rootConverter));
  }

  public <F, V> JsonbMapAdapter<T> setValueConverter(String[] paths, Function<F, V> converter) {
    jsonValueParser.setValueConverter(paths, converter);
    return this;
  }

  public <F, V> JsonbMapAdapter<T> setValueConverterPattern(String[] patterns, Function<F, V> converter) {
    jsonValueParser.setValueConverterPattern(patterns, converter);
    return this;
  }

  public JsonbMapAdapter<T> setNestedMapConverter(Function<Map<String, Object>, Object> nestedMapConverter) {
    jsonValueParser.setNestedMapConverter(nestedMapConverter);
    return this;
  }

  @Override
  public JsonObject adaptToJson(T root) throws Exception {
    var rootMap = convertMap(root);
    return Json.createObjectBuilder(rootMap).build();
  }

  @Override
  public T adaptFromJson(JsonObject root) throws Exception {
    if (root.getValueType() != JsonValue.ValueType.OBJECT) {
      throw new IllegalArgumentException("Expected a JSON object.");
    }

    var value = jsonValueParser.parseRoot(root);
    return ObjectUtils.cast(value);
  }

  protected Map<String, Object> convertMap(Map<?, ?> map) {
    var result = new LinkedHashMap<String, Object>();

    for (var entry : map.entrySet()) {
      if (!(entry.getKey() instanceof String key)) {
        throw new IllegalArgumentException("Expected a non-null String map key.");
      }

      result.put(key, convertValue(entry.getValue()));
    }
    return result;
  }

  protected Object convertValue(Object value) {
    if (value == null || value instanceof JsonValue) {
      return value;
    }

    // Java date/time types
    if (value instanceof TemporalAccessor || value instanceof TemporalAmount) {
      return value.toString();
    }

    // ENUM
    if (value instanceof Enum<?> enumValue) {
      return enumValue.name();
    }

    // ENUM
    if (value instanceof UUID uuid) {
      return uuid.toString();
    }

    // Character
    if (value instanceof Character) {
      return value.toString();
    }

    // Map
    if (value instanceof Map<?, ?> map) {
      return convertMap(map);
    }

    // Collection
    if (value instanceof Collection<?> collection) {
      var list = new ArrayList<Object>(collection.size());

      for (var element : collection) {
        list.add(convertValue(element));
      }
      return list;
    }

    // Array, including primitive arrays
    if (value.getClass().isArray()) {
      var length = Array.getLength(value);
      var list = new ArrayList<Object>(length);

      for (int i = 0; i < length; i++) {
        list.add(convertValue(Array.get(value, i)));
      }
      return list;
    }

    // JSON-compatible values are handled by JSON-P.
    return value;
  }
}
