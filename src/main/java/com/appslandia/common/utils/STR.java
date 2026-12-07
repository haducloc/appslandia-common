// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.utils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 *
 * @author Loc Ha
 *
 */
@SuppressWarnings("el-syntax")
public class STR {

  public static final Object MISSED_VALUE = new Object() {
  };

  private static final Pattern PARAM_HOLDER_PATTERN = Pattern.compile("\\$\\{[^}]*(?:}|\\z)");

  public static String format(String str, Map<String, Object> parameters) throws IllegalArgumentException {
    if (str == null) {
      return null;
    }
    return format(str, (varsExpr) -> {

      var resolvedVal = SYS.resolve(varsExpr, parameters);
      return (resolvedVal != null) ? resolvedVal : MISSED_VALUE;
    });
  }

  public static String format(String str, Function<String, Object> parameters) throws IllegalArgumentException {
    if (str == null) {
      return null;
    }
    var out = new StringBuilder((int) (1.25 * str.length()));
    var matcher = PARAM_HOLDER_PATTERN.matcher(str);

    var prevEnd = 0;
    while (matcher.find()) {

      // Non-expression
      out.append(str.substring(prevEnd, matcher.start()));

      // ${variables}
      var varsExpr = matcher.group();
      validateVarsExpr(varsExpr);

      var exprValue = parameters.apply(varsExpr);
      if (exprValue == MISSED_VALUE) {
        throw new IllegalArgumentException(STR.fmt("Missing value for expression: '{}'.", varsExpr));
      }

      out.append(String.valueOf(exprValue));
      prevEnd = matcher.end();
    }
    if (prevEnd < str.length()) {
      out.append(str.substring(prevEnd));
    }
    return out.toString();
  }

  public static String format(String str, Object... parameters) throws IllegalArgumentException {
    if (str == null) {
      return null;
    }
    return format(str, (varsExpr) -> {
      var indexStr = varsExpr.substring(2, varsExpr.length() - 1).strip();
      try {
        var index = Integer.parseInt(indexStr);
        return ((0 <= index) && (index < parameters.length)) ? parameters[index] : MISSED_VALUE;

      } catch (NumberFormatException ex) {
        throw new IllegalArgumentException(STR.fmt("Invalid indexed placeholder: '{}'.", varsExpr), ex);
      }
    });
  }

  // {}
  private static final Pattern SEQ_HOLDER_PATTERN = Pattern.compile("\\{\\s*}");

  public static String fmt(String str, Object... entries) throws IllegalArgumentException {
    if (str == null) {
      return null;
    }
    var out = new StringBuilder(str.length() + entries.length * 16);
    var matcher = SEQ_HOLDER_PATTERN.matcher(str);

    var index = -1;
    var prevEnd = 0;
    while (matcher.find()) {

      // Non entry
      out.append(str.substring(prevEnd, matcher.start()));

      index++;
      var entryValue = ((0 <= index) && (index < entries.length)) ? entries[index] : MISSED_VALUE;

      if (entryValue == MISSED_VALUE) {
        throw new IllegalArgumentException(STR.fmt("Missing value for parameter at index {}.", index));
      }

      var valueAsStr = String.valueOf(entryValue);
      out.append(valueAsStr);

      prevEnd = matcher.end();
    }
    if (prevEnd < str.length()) {
      out.append(str.substring(prevEnd));
    }
    return out.toString();
  }

  public static StringFormat toStringFormat(String format) throws IllegalArgumentException {
    Arguments.notNull(format);

    var outLen = 0;
    List<StringFormat.Chunk> chunks = new ArrayList<>();
    var matcher = PARAM_HOLDER_PATTERN.matcher(format);

    var prevEnd = 0;
    while (matcher.find()) {

      // Non-expression
      var chunk = format.substring(prevEnd, matcher.start());
      if (!chunk.isEmpty()) {
        chunks.add(new StringFormat.Chunk(chunk, false, null));
        outLen += chunk.length();
      }

      // ${variables}
      var varsExpr = matcher.group();
      validateVarsExpr(varsExpr);

      chunks.add(new StringFormat.Chunk(null, true, varsExpr));

      outLen += 16;
      prevEnd = matcher.end();
    }
    if (prevEnd < format.length()) {
      var chunk = format.substring(prevEnd);
      if (!chunk.isEmpty()) {
        chunks.add(new StringFormat.Chunk(chunk, false, null));
        outLen += chunk.length();
      }
    }
    return new StringFormat(outLen, chunks);
  }

  private static void validateVarsExpr(String expr) throws IllegalArgumentException {
    if (!SYS.VARS_PATTERN.matcher(expr).matches()) {
      throw new IllegalArgumentException(STR.fmt("Invalid expression: '{}'.", expr));
    }
  }
}
