// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.utils;

import java.lang.reflect.Array;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.Duration;
import java.time.temporal.Temporal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 *
 *
 * @author Loc Ha
 *
 */
public class URLUtils {

  public static boolean isRelativeUri(String uri) {
    Arguments.notNull(uri);

    if (!uri.startsWith("/") || uri.startsWith("//")) {
      return false;
    }

    try {
      return !URI.create(uri).isAbsolute();
    } catch (IllegalArgumentException ex) {
      return false;
    }
  }

  public static String toQueryParams(Map<String, Object> parameterMap) {
    if (parameterMap == null) {
      return null;
    }
    var sb = new StringBuilder(parameterMap.size() * 16);

    for (Map.Entry<String, Object> param : parameterMap.entrySet()) {
      if (!hasQueryValue(param.getValue())) {
        continue;
      }

      if (sb.length() > 0) {
        sb.append('&');
      }
      addQueryParam(sb, param.getKey(), param.getValue());
    }
    return sb.length() > 0 ? sb.toString() : null;
  }

  private static boolean hasQueryValue(Object value) {
    if (value == null) {
      return false;
    }

    return !value.getClass().isArray() || Array.getLength(value) > 0;
  }

  private static boolean isBasicValue(Object value) {
    return value instanceof String || value instanceof Number || value instanceof Boolean || value instanceof Temporal
        || value instanceof Duration || value instanceof Enum<?> || value instanceof UUID;
  }

  private static void validateQueryValue(Object value) {
    Arguments.notNull(value);

    if (isBasicValue(value)) {
      return;
    }

    if (value.getClass().isArray()) {
      var len = Array.getLength(value);

      for (var i = 0; i < len; i++) {
        var subVal = Array.get(value, i);

        if (subVal != null && !isBasicValue(subVal)) {
          throw new IllegalArgumentException("Unsupported value type: " + subVal.getClass());
        }
      }
      return;
    }
    throw new IllegalArgumentException("Unsupported value type: " + value.getClass());
  }

  public static void addQueryParam(StringBuilder sb, String name, Object value) {
    Arguments.notNull(name);
    Arguments.isTrue(!name.isEmpty());
    validateQueryValue(value);

    // Basic Types
    if (!value.getClass().isArray()) {
      sb.append(URLEncoding.encodeParam(name)).append('=').append(URLEncoding.encodeParam(value.toString()));
      return;
    }

    // Array
    var len = Array.getLength(value);

    for (var i = 0; i < len; i++) {
      if (i > 0) {
        sb.append('&');
      }
      var subVal = Array.get(value, i);

      sb.append(URLEncoding.encodeParam(name)).append('=');
      if (subVal != null) {
        sb.append(URLEncoding.encodeParam(subVal.toString()));
      }
    }
  }

  public static String validQueryOrNull(String queryString) {
    if (queryString == null) {
      return null;
    }
    try {
      var params = parseParams(queryString, new LinkedHashMap<>());
      return toQueryParams(params);

    } catch (IllegalArgumentException ex) {
      return null;
    }
  }

  public static String toUrl(String url, Map<String, Object> moreParameters) {
    if (moreParameters == null || moreParameters.isEmpty()) {
      return url;
    }
    try {
      var uri = new URI(url);
      var query = toQueryParams(moreParameters);

      if (query == null) {
        return url;
      }
      Arguments.isTrue(!uri.isOpaque(), "Opaque URI is not supported.");

      var sb = new StringBuilder(url.length() + query.length() + 1);

      // URI without fragment
      var fragmentIdx = url.indexOf('#');

      if (fragmentIdx >= 0) {
        sb.append(url, 0, fragmentIdx);
      } else {
        sb.append(url);
      }

      // Query
      var rawQuery = uri.getRawQuery();

      if (rawQuery == null) {
        sb.append('?');
      } else if (!rawQuery.isEmpty()) {
        sb.append('&');
      }

      sb.append(query);

      // Fragment
      if (fragmentIdx >= 0) {
        sb.append(url, fragmentIdx, url.length());
      }

      return sb.toString();

    } catch (URISyntaxException ex) {
      throw new IllegalArgumentException(ex);
    }
  }

  public static Map<String, Object> parseParams(String queryString, Map<String, Object> params) {
    if (queryString == null) {
      return params;
    }

    var startIdx = 0;
    int endIdx;

    while ((endIdx = queryString.indexOf('&', startIdx)) != -1) {
      var pair = queryString.substring(startIdx, endIdx);

      if (!parsePair(pair, params)) {
        throw new IllegalArgumentException(STR.fmt("queryString '{}' is invalid.", queryString));
      }
      startIdx = endIdx + 1;
    }
    if (startIdx < queryString.length()) {
      var pair = queryString.substring(startIdx);

      if (!parsePair(pair, params)) {
        throw new IllegalArgumentException(STR.fmt("queryString '{}' is invalid.", queryString));
      }
    }
    return params;
  }

  private static boolean parsePair(String pair, Map<String, Object> params) {
    var idx = pair.indexOf('=');
    if (idx <= 0) {
      return false;
    }

    var name = URLEncoding.decodeParam(pair.substring(0, idx));
    var value = pair.substring(idx + 1);
    var decodedVal = !value.isEmpty() ? URLEncoding.decodeParam(value) : null;

    // String[] Value
    if (!params.containsKey(name)) {
      params.put(name, decodedVal);

    } else {
      var addedValue = params.get(name);
      if (addedValue == null || addedValue instanceof String) {
        params.put(name, new String[] { (String) addedValue, decodedVal });
      } else {
        params.put(name, ArrayUtils.append((String[]) addedValue, new String[] { decodedVal }));
      }
    }
    return true;
  }
}
