// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.utils;

import java.util.Arrays;
import java.util.stream.Collectors;

import com.appslandia.common.base.Config;
import com.appslandia.common.base.SimpleConfig;

/**
 *
 * @author Loc Ha
 *
 */
public class ConfigUtils {

  public static String[] splitPair(String pair, char separator) {
    if (pair == null) {
      return null;
    }

    var idx = pair.indexOf(separator);
    if (idx <= 0) {
      return null;
    }

    var key = pair.substring(0, idx).strip();
    var value = pair.substring(idx + 1).strip();

    if (key.isEmpty()) {
      return null;
    }

    return new String[] { key, value.isEmpty() ? null : value };
  }

  public static Config toConfig(String multilineValues) {
    return toConfig(multilineValues, ',', '=');
  }

  public static Config toConfig(String multilineValues, char entrySeparator, char kvSeparator) {
    var map = new SimpleConfig();

    for (var entry : toMultilineValues(multilineValues, entrySeparator)) {
      var index = entry.indexOf(kvSeparator);

      if (index < 0) {
        throw new IllegalArgumentException("Invalid config entry: " + entry);
      }

      var key = entry.substring(0, index).strip();
      if (key.isEmpty()) {
        throw new IllegalArgumentException("Config key cannot be empty: " + entry);
      }

      var value = entry.substring(index + 1).strip();
      map.set(key, value.isEmpty() ? null : value);
    }
    return map;
  }

  public static String[] toMultilineValues(String multilineValues, char valueSeparator) {
    if (multilineValues == null) {
      return StringUtils.EMPTY_ARRAY;
    }
    var lines = SplitUtils.splitByLine(multilineValues);

    var joined = Arrays.stream(lines).filter(p -> !p.startsWith("//"))
        .collect(Collectors.joining(String.valueOf(valueSeparator)));

    return SplitUtils.split(joined, valueSeparator);
  }

  public static String toSinglelineValues(String multilineValues, char valueSeparator) {
    var values = toMultilineValues(multilineValues, valueSeparator);
    if (values.length == 0) {
      return null;
    }
    var sepStr = (valueSeparator == ' ') ? " " : valueSeparator + " ";
    return String.join(sepStr, values);
  }
}
