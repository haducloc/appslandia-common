// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.json;

import java.lang.reflect.Type;
import java.util.Map;
import java.util.function.Function;

import com.appslandia.common.utils.ObjectUtils;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSyntaxException;

/**
 *
 * @author Loc Ha
 *
 */
public class GsonMapAdapter<T extends Map<String, Object>> implements JsonDeserializer<T> {

  final JsonValueParser jsonValueParser = new JsonValueParser().setJsonValueConverter(GsonJsonValueConverter.INSTANCE);

  public GsonMapAdapter(Function<Map<String, Object>, T> rootConverter) {
    jsonValueParser.setRootConverter(ObjectUtils.cast(rootConverter));
  }

  public <F, V> GsonMapAdapter<T> setValueConverter(String[] paths, Function<F, V> converter) {
    jsonValueParser.setValueConverter(paths, converter);
    return this;
  }

  public <F, V> GsonMapAdapter<T> setValueConverterPattern(String[] patterns, Function<F, V> converter) {
    jsonValueParser.setValueConverterPattern(patterns, converter);
    return this;
  }

  public GsonMapAdapter<T> setNestedMapConverter(Function<Map<String, Object>, Object> nestedMapConverter) {
    jsonValueParser.setNestedMapConverter(nestedMapConverter);
    return this;
  }

  @Override
  public T deserialize(JsonElement root, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
    if (!root.isJsonObject()) {
      throw new JsonSyntaxException("Expected a JSON object.");
    }

    var value = jsonValueParser.parseRoot(root);
    return ObjectUtils.cast(value);
  }
}
