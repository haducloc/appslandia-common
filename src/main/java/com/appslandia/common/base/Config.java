// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.base;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.format.DateTimeParseException;
import java.util.Iterator;
import java.util.Map;
import java.util.Properties;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

import com.appslandia.common.utils.ParseUtils;
import com.appslandia.common.utils.STR;
import com.appslandia.common.utils.SYS;
import com.appslandia.common.utils.SplitUtils;
import com.appslandia.common.utils.SplittingBehavior;
import com.appslandia.common.utils.StringUtils;

/**
 *
 * @author Loc Ha
 *
 */
public interface Config {

  Iterator<String> getKeys();

  String getString(String key);

  default public Properties toProperties(Predicate<String> keyFilter) {
    var props = new Properties();
    apply(keyFilter, key -> {

      var value = getString(key);
      props.put(key, (value != null) ? value : StringUtils.EMPTY_STRING);

    });
    return props;
  }

  default public void apply(Predicate<String> keyFilter, Consumer<String> keyConsumer) {
    var iter = getKeys();

    while (iter.hasNext()) {
      var key = iter.next();

      if (keyFilter.test(key)) {
        keyConsumer.accept(key);
      }
    }
  }

  // String

  default public String getStringReq(String key) throws IllegalStateException {
    var value = getString(key);
    if (value == null) {
      throw failedGet("getStringReq", key);
    }
    return value;
  }

  default public String getString(String key, String ifNull) {
    var value = getString(key);
    return (value != null) ? value : ifNull;
  }

  // String Array

  default public String[] getStringArrayReq(String key) throws IllegalStateException {
    var value = getString(key);
    if (value == null) {
      throw failedGet("getStringArrayReq", key);
    }

    var values = SplitUtils.splitByComma(value, SplittingBehavior.SKIP_NULL);
    if (values.length == 0) {
      throw failedGet("getStringArrayReq", key);
    }
    return values;
  }

  default public String[] getStringArray(String key) {
    var value = getString(key);
    if (value == null) {
      return StringUtils.EMPTY_ARRAY;
    }
    return SplitUtils.splitByComma(value, SplittingBehavior.SKIP_NULL);
  }

  // Boolean

  default public boolean getBool(String key) throws IllegalStateException {
    var value = getString(key);
    if (value == null) {
      throw failedGet("getBool", key);
    }
    try {
      return ParseUtils.parseBool(value);
    } catch (BoolFormatException ex) {
      throw failedGet("getBool", key, ex);
    }
  }

  default public boolean getBool(String key, boolean ifNullOrInvalid) {
    var value = getString(key);
    return (value != null) ? ParseUtils.parseBool(value, ifNullOrInvalid) : ifNullOrInvalid;
  }

  default public Boolean getBoolOpt(String key) throws IllegalStateException {
    var value = getString(key);
    if (value == null) {
      return null;
    }
    try {
      return ParseUtils.parseBool(value);
    } catch (BoolFormatException ex) {
      throw failedGet("getBoolOpt", key, ex);
    }
  }

  default public Boolean getBoolOpt(String key, Boolean ifNullOrInvalid) {
    var value = getString(key);
    return (value != null) ? ParseUtils.parseBoolOpt(value, ifNullOrInvalid) : ifNullOrInvalid;
  }

  // Integer

  default public int getInt(String key) throws IllegalStateException {
    var value = getString(key);
    if (value == null) {
      throw failedGet("getInt", key);
    }
    try {
      return ParseUtils.parseInt(value);
    } catch (NumberFormatException ex) {
      throw failedGet("getInt", key, ex);
    }
  }

  default public int getInt(String key, int ifNullOrInvalid) {
    var value = getString(key);
    return (value != null) ? ParseUtils.parseInt(value, ifNullOrInvalid) : ifNullOrInvalid;
  }

  default public Integer getIntOpt(String key) throws IllegalStateException {
    var value = getString(key);
    if (value == null) {
      return null;
    }
    try {
      return ParseUtils.parseInt(value);
    } catch (NumberFormatException ex) {
      throw failedGet("getIntOpt", key, ex);
    }
  }

  default public Integer getIntOpt(String key, Integer ifNullOrInvalid) {
    var value = getString(key);
    return (value != null) ? ParseUtils.parseIntOpt(value, ifNullOrInvalid) : ifNullOrInvalid;
  }

  // Long

  default public long getLong(String key) throws IllegalStateException {
    var value = getString(key);
    if (value == null) {
      throw failedGet("getLong", key);
    }
    try {
      return ParseUtils.parseLong(value);
    } catch (NumberFormatException ex) {
      throw failedGet("getLong", key, ex);
    }
  }

  default public long getLong(String key, long ifNullOrInvalid) {
    var value = getString(key);
    return (value != null) ? ParseUtils.parseLong(value, ifNullOrInvalid) : ifNullOrInvalid;
  }

  default public Long getLongOpt(String key) throws IllegalStateException {
    var value = getString(key);
    if (value == null) {
      return null;
    }
    try {
      return ParseUtils.parseLong(value);
    } catch (NumberFormatException ex) {
      throw failedGet("getLongOpt", key, ex);
    }
  }

  default public Long getLongOpt(String key, Long ifNullOrInvalid) {
    var value = getString(key);
    return (value != null) ? ParseUtils.parseLongOpt(value, ifNullOrInvalid) : ifNullOrInvalid;
  }

  // Double

  default public double getDouble(String key) throws IllegalStateException {
    var value = getString(key);
    if (value == null) {
      throw failedGet("getDouble", key);
    }
    try {
      return ParseUtils.parseDouble(value);
    } catch (NumberFormatException ex) {
      throw failedGet("getDouble", key, ex);
    }
  }

  default public double getDouble(String key, double ifNullOrInvalid) {
    var value = getString(key);
    return (value != null) ? ParseUtils.parseDouble(value, ifNullOrInvalid) : ifNullOrInvalid;
  }

  default public Double getDoubleOpt(String key) throws IllegalStateException {
    var value = getString(key);
    if (value == null) {
      return null;
    }
    try {
      return ParseUtils.parseDouble(value);
    } catch (NumberFormatException ex) {
      throw failedGet("getDoubleOpt", key, ex);
    }
  }

  default public Double getDoubleOpt(String key, Double ifNullOrInvalid) {
    var value = getString(key);
    return (value != null) ? ParseUtils.parseDoubleOpt(value, ifNullOrInvalid) : ifNullOrInvalid;
  }

  // BigDecimal

  default public BigDecimal getDecimalReq(String key) throws IllegalStateException {
    var value = getString(key);
    if (value == null) {
      throw failedGet("getDecimalReq", key);
    }
    try {
      return ParseUtils.parseDecimal(value);
    } catch (NumberFormatException ex) {
      throw failedGet("getDecimalReq", key, ex);
    }
  }

  default public BigDecimal getDecimal(String key) throws IllegalStateException {
    var value = getString(key);
    if (value == null) {
      return null;
    }
    try {
      return ParseUtils.parseDecimal(value);
    } catch (NumberFormatException ex) {
      throw failedGet("getDecimal", key, ex);
    }
  }

  default public BigDecimal getDecimal(String key, BigDecimal ifNullOrInvalid) {
    var value = getString(key);
    return (value != null) ? ParseUtils.parseDecimal(value, ifNullOrInvalid) : ifNullOrInvalid;
  }

  // Duration

  default public Duration getDurationReq(String key) throws IllegalStateException {
    var value = getString(key);
    if (value == null) {
      throw failedGet("getDurationReq", key);
    }
    try {
      return ParseUtils.parseDuration(value);
    } catch (DateTimeParseException ex) {
      throw failedGet("getDurationReq", key, ex);
    }
  }

  default public Duration getDuration(String key) throws IllegalStateException {
    var value = getString(key);
    if (value == null) {
      return null;
    }
    try {
      return ParseUtils.parseDuration(value);
    } catch (DateTimeParseException ex) {
      throw failedGet("getDuration", key, ex);
    }
  }

  default public Duration getDuration(String key, Duration ifNullOrInvalid) {
    var value = getString(key);
    return (value != null) ? ParseUtils.parseDuration(value, ifNullOrInvalid) : ifNullOrInvalid;
  }

  // Enum

  default public <E extends Enum<E>> E getEnumReq(String key, Class<E> type) throws IllegalStateException {
    var value = getString(key);
    if (value == null) {
      throw failedGet("getEnumReq", key);
    }
    try {
      return ParseUtils.parseEnum(value, type);
    } catch (IllegalArgumentException ex) {
      throw failedGet("getEnumReq", key, ex);
    }
  }

  default public <E extends Enum<E>> E getEnum(String key, Class<E> type) throws IllegalStateException {
    var value = getString(key);
    if (value == null) {
      return null;
    }
    try {
      return ParseUtils.parseEnum(value, type);
    } catch (IllegalArgumentException ex) {
      throw failedGet("getEnum", key, ex);
    }
  }

  default public <E extends Enum<E>> E getEnum(String key, Class<E> type, E ifNullOrInvalid) {
    var value = getString(key);
    return ParseUtils.parseEnum(value, type, ifNullOrInvalid);
  }

  // Other

  default public <T> T getValue(String key, Function<String, T> converter) {
    var value = getString(key);
    return converter.apply(value);
  }

  // Shared exception helpers

  private static IllegalStateException failedGet(String method, String key) {
    return new IllegalStateException(STR.fmt("Failed to {}('{}')", method, key));
  }

  private static IllegalStateException failedGet(String method, String key, Exception cause) {
    return new IllegalStateException(STR.fmt("Failed to {}('{}')", method, key), cause);
  }

  // Resolve

  default public String resolve(String key) throws IllegalStateException {
    return resolve(key, (Map<String, Object>) null);
  }

  default public String resolve(String key, Map<String, Object> fallbackConfigValues) throws IllegalStateException {
    return doResolve(key, fallbackConfigValues, 0);
  }

  private String doResolve(String key, Map<String, Object> fallbackConfigValues, int depth)
      throws IllegalStateException {

    var value = getString(key);
    if (value == null) {
      return null;
    }

    // Limit recursive resolution
    if (depth > 10) {
      throw new IllegalStateException("Configuration resolution depth exceeded (possible circular reference).");
    }

    try {
      return STR.format(value, (varsExpr) -> {

        var resolvedValue = SYS.resolve(varsExpr, new MapAccessor<String, Object>() {

          @Override
          public Object get(Object key) {
            var resolved = doResolve((String) key, fallbackConfigValues, depth + 1);
            if (resolved != null) {
              return resolved;
            }
            return (fallbackConfigValues != null) ? fallbackConfigValues.get(key) : null;
          }
        });

        return (resolvedValue != null) ? resolvedValue : STR.MISSED_VALUE;
      });

    } catch (IllegalArgumentException ex) {
      throw new IllegalStateException(STR.fmt("Failed to resolve configuration key '{}'.", key), ex);
    }
  }

  default public String resolve(String key, Object... parameters) throws IllegalStateException {
    var value = getString(key);
    if (value == null) {
      return null;
    }

    try {
      return STR.format(value, parameters);

    } catch (IllegalArgumentException ex) {
      throw new IllegalStateException(STR.fmt("Failed to resolve configuration key '{}'.", key), ex);
    }
  }
}
