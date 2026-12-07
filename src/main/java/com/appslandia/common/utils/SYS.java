// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.utils;

import java.util.Map;
import java.util.regex.Pattern;

/**
 *
 * @author Loc Ha
 *
 */
public class SYS {

  public static String getProp(String key) {
    return StringUtils.trimToNull(System.getProperty(key));
  }

  public static String getEnv(String key) {
    return StringUtils.trimToNull(System.getenv(key));
  }

  /**
   * Resolves the expression without external parameters.
   *
   * @see #resolve(String, Map)
   */
  public static String resolve(String expr) {
    return resolve(expr, (Map<String, Object>) null);
  }

  // ${sys.prop1, env.var2, param3}
  // ${sys.prop1, env.var2, param3:defaultValue}
  // ${param1, sys.prop2, env.var3:defaultValue}
  // ${param1, env.var2, sys.prop3:defaultValue}

  // @formatter:off
  static final Pattern VARS_PATTERN = Pattern.compile(
     """
      \\$\\{\\s*((?!(?:env|sys)\\.\\s*[,}:])[a-z\\d_.-]+\\s*\
      (?:,\\s*(?!(?:env|sys)\\.\\s*[,}:])[a-z\\d_.-]+\\s*)*)\
      (?::([^,{}]*))?\\}""",
     Pattern.CASE_INSENSITIVE);
  // @formatter:on

  /**
   * Expression format: {@code ${var1, var2, ...:defaultValue}}. Variables prefixed with {@code sys.} resolve system
   * properties, {@code env.} resolve environment variables, and unprefixed variables resolve supplied parameters.
   * Variables are evaluated in declaration order. Returns the first resolved value, the optional default value, or
   * {@code null} if none is resolved.
   */
  public static String resolve(String expr, Map<String, Object> parameters) throws IllegalArgumentException {
    Arguments.notNull(expr);

    var matcher = VARS_PATTERN.matcher(expr);
    if (!matcher.matches()) {
      throw new IllegalArgumentException(STR.fmt("Invalid expression: '{}'.", expr));
    }

    var varsStr = matcher.group(1).strip();
    var vars = SplitUtils.splitByComma(varsStr);
    for (String var : vars) {

      // ENV
      if (StringUtils.startsWithIgnoreCase(var, "env.")) {
        var resolvedValue = getEnv(var.substring(4));
        if (resolvedValue != null) {
          return resolvedValue;
        }
      }
      // SYS
      else if (StringUtils.startsWithIgnoreCase(var, "sys.")) {
        var resolvedValue = getProp(var.substring(4));
        if (resolvedValue != null) {
          return resolvedValue;
        }
      }
      // PARAMETERS
      else if (parameters != null) {
        var parValue = parameters.get(var);
        if (parValue != null) {
          return parValue.toString();
        }
      }
    }
    return StringUtils.trimToNull(matcher.group(2));
  }
}
