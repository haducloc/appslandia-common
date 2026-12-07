// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.json;

import java.lang.reflect.Type;
import java.time.OffsetDateTime;

import com.appslandia.common.utils.ParseUtils;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;

/**
 *
 * @author Loc Ha
 *
 */
public class GsonOffsetDateTimeSerializer extends GsonTemporalSerializer<OffsetDateTime> {

  @Override
  public OffsetDateTime deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context)
      throws JsonParseException {
    return ParseUtils.parseOffsetDateTime(getAsString(json));
  }
}
