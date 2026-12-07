// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.json;

import java.lang.reflect.Type;
import java.time.temporal.Temporal;

import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import com.google.gson.JsonSyntaxException;

/**
 *
 * @author Loc Ha
 *
 */
public abstract class GsonTemporalSerializer<T extends Temporal> implements JsonSerializer<T>, JsonDeserializer<T> {

  @Override
  public JsonElement serialize(T src, Type typeOfSrc, JsonSerializationContext context) {
    return new JsonPrimitive(src.toString());
  }

  protected String getAsString(JsonElement json) {
    if (!json.isJsonPrimitive() || !json.getAsJsonPrimitive().isString()) {
      throw new JsonSyntaxException("Expected a JSON string for temporal value.");
    }
    return json.getAsString();
  }
}
