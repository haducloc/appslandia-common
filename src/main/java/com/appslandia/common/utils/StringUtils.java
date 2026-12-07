// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.utils;

import java.util.Collection;
import java.util.Locale;
import java.util.StringJoiner;

/**
 *
 * @author Loc Ha
 *
 */
public class StringUtils {

  public static final String EMPTY_STRING = "";
  public static final String NULL_STRING = "null";

  public static final String[] EMPTY_ARRAY = {};

  public static String toLowerCase(String str) {
    return toLowerCase(str, Locale.ROOT);
  }

  public static String toLowerCase(String str, Locale locale) {
    if (str == null || str.isEmpty()) {
      return str;
    }
    return str.toLowerCase(locale);
  }

  public static String toUpperCase(String str) {
    return toUpperCase(str, Locale.ROOT);
  }

  public static String toUpperCase(String str, Locale locale) {
    if (str == null || str.isEmpty()) {
      return str;
    }
    return str.toUpperCase(locale);
  }

  public static String firstLowerCase(String str) {
    return firstLowerCase(str, Locale.ROOT);
  }

  public static String firstLowerCase(String str, Locale locale) {
    if (str == null || str.isEmpty()) {
      return str;
    }
    return str.substring(0, 1).toLowerCase(locale) + str.substring(1);
  }

  public static String firstUpperCase(String str) {
    return firstUpperCase(str, Locale.ROOT);
  }

  public static String firstUpperCase(String str, Locale locale) {
    if (str == null || str.isEmpty()) {
      return str;
    }
    return str.substring(0, 1).toUpperCase(locale) + str.substring(1);
  }

  public static String trimToNull(String str) {
    return trimToDefault(str, null);
  }

  public static String trimToEmpty(String str) {
    return (str != null) ? str.strip() : EMPTY_STRING;
  }

  public static String trimToDefault(String str, String defaultValue) {
    if (str == null || str.isEmpty()) {
      return defaultValue;
    }

    str = str.strip();
    return !str.isEmpty() ? str : defaultValue;
  }

  public static String trimChar(String str, char charToTrim) {
    if (str == null) {
      return null;
    }

    var start = -1;
    while ((++start < str.length()) && (str.charAt(start) == charToTrim)) {
    }

    var end = str.length();
    while ((--end >= 0) && (str.charAt(end) == charToTrim)) {
    }

    if (start > end) {
      return null;
    }

    return str.substring(start, end + 1);
  }

  public static int computeLength(String... values) {
    var length = 0;

    for (var value : values) {
      if (value != null) {
        length += value.length();
      }
    }
    return length;
  }

  public static boolean isNullOrEmpty(String str) {
    return (str == null) || str.isEmpty();
  }

  public static boolean isNullOrBlank(String str) {
    return (str == null) || str.isBlank();
  }

  public static boolean equalsIgnoreCase(String str1, String str2) {
    return (str1 == null) ? (str2 == null) : str1.equalsIgnoreCase(str2);
  }

  public static boolean startsWithIgnoreCase(String str, String substr) {
    Arguments.notNull(str);
    Arguments.notNull(substr);

    return substr.isEmpty() || str.regionMatches(true, 0, substr, 0, substr.length());
  }

  public static boolean endsWithIgnoreCase(String str, String substr) {
    Arguments.notNull(str);
    Arguments.notNull(substr);

    return substr.isEmpty() || str.regionMatches(true, str.length() - substr.length(), substr, 0, substr.length());
  }

  public static boolean containsIgnoreCase(String str, String substr) {
    Arguments.notNull(str);
    Arguments.notNull(substr);

    if (substr.isEmpty()) {
      return true;
    }

    var maxOffset = str.length() - substr.length();
    for (var offset = 0; offset <= maxOffset; offset++) {

      if (str.regionMatches(true, offset, substr, 0, substr.length())) {
        return true;
      }
    }
    return false;
  }

  public static String join(char delimiter, boolean willWrap, Iterable<String> elements) {
    Arguments.notNull(elements);

    if (elements instanceof Collection) {
      Collection<String> col = ObjectUtils.cast(elements);
      if (col.isEmpty()) {
        return null;
      }
    }

    var sep = String.valueOf(delimiter);
    var joiner = willWrap ? new StringJoiner(sep, sep, sep) : new StringJoiner(sep);

    for (String cs : elements) {
      joiner.add(cs);
    }
    return joiner.toString();
  }

  public static String join(char delimiter, boolean willWrap, String... elements) {
    Arguments.notNull(elements);

    if (elements.length == 0) {
      return null;
    }

    return join(delimiter, willWrap, new ArrayUtils.ArrayIterable<>(elements));
  }

  public static String zeroPadDigits(int value, int digits) {
    Arguments.isTrue(digits > 0, "digits must be a positive integer.");

    if (value >= 0) {
      return String.format(Locale.ROOT, "%0" + digits + "d", value);
    }

    var mag = -((long) value);
    return String.format(Locale.ROOT, "-%0" + digits + "d", mag);
  }

  public static boolean isPrintableAscii(String value) {
    Arguments.notNull(value);

    for (var i = 0; i < value.length(); i++) {
      var c = value.charAt(i);
      if (c < 32 || c > 126) {
        return false;
      }
    }
    return true;
  }

  public static String maskStart(Object value, int len) {
    if (value == null) {
      return null;
    }

    var content = value.toString();
    var maskLen = Math.min(Math.max(len, 0), content.length());

    return "*".repeat(maskLen) + content.substring(maskLen);
  }

  public static String maskEnd(Object value, int len) {
    if (value == null) {
      return null;
    }

    var content = value.toString();
    var maskLen = Math.min(Math.max(len, 0), content.length());

    return content.substring(0, content.length() - maskLen) + "*".repeat(maskLen);
  }

  public static String maskExceptStart(Object value, int len) {
    if (value == null) {
      return null;
    }

    var content = value.toString();
    var visibleLen = Math.min(Math.max(len, 0), content.length());

    return content.substring(0, visibleLen) + "*".repeat(content.length() - visibleLen);
  }

  public static String maskExceptEnd(Object value, int len) {
    if (value == null) {
      return null;
    }

    var content = value.toString();
    var visibleLen = Math.min(Math.max(len, 0), content.length());

    return "*".repeat(content.length() - visibleLen) + content.substring(content.length() - visibleLen);
  }
}
