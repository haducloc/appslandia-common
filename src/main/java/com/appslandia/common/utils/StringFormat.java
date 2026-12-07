// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.utils;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 *
 * @author Loc Ha
 *
 */
public class StringFormat {

  final int outLen;
  final List<Chunk> chunks;

  StringFormat(int outLen, List<Chunk> chunks) {
    this.outLen = outLen;
    this.chunks = chunks;
  }

  public void format(Function<String, Object> parameters, StringBuilder out) throws IllegalArgumentException {
    for (Chunk chunk : chunks) {
      if (chunk.isVar) {
        var resolvedVal = parameters.apply(chunk.expr);

        if (resolvedVal == STR.MISSED_VALUE) {
          throw new IllegalArgumentException(STR.fmt("Missing value for expression: '{}'.", chunk.expr));
        }

        var valueAsStr = String.valueOf(resolvedVal);
        out.append(valueAsStr);

      } else {
        out.append(chunk.text);
      }
    }
  }

  public String format(Map<String, Object> parameters) throws IllegalArgumentException {
    return format((varsExpr) -> {

      var resolvedVal = SYS.resolve(varsExpr, parameters);
      return (resolvedVal != null) ? resolvedVal : STR.MISSED_VALUE;
    });
  }

  public String format(Object... parameters) throws IllegalArgumentException {
    return format((varsExpr) -> {
      var indexStr = varsExpr.substring(2, varsExpr.length() - 1).strip();
      try {
        var index = Integer.parseInt(indexStr);
        return ((0 <= index) && (index < parameters.length)) ? parameters[index] : STR.MISSED_VALUE;

      } catch (NumberFormatException ex) {
        throw new IllegalArgumentException(STR.fmt("Invalid indexed placeholder: '{}'.", varsExpr), ex);
      }
    });
  }

  public String format(Function<String, Object> parameters) throws IllegalArgumentException {
    var sb = new StringBuilder(outLen);

    format(parameters, sb);
    return sb.toString();
  }

  static record Chunk(String text, boolean isVar, String expr) {
  }
}
