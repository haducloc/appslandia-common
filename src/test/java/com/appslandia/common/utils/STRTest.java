// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.utils;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 *
 * @author Loc Ha
 *
 */
public class STRTest {
  @Test
  public void test_format_map() {
    var parameters = new HashMap<String, Object>();
    parameters.put("name", "Alice");
    parameters.put("port", 8080);
    parameters.put("nil", null);
    parameters.put("empty", "");
    parameters.put("literal", "${other} $5 \\path");
    Assertions.assertEquals("Hello Alice:8080", STR.format("Hello ${name}:${port}", parameters));
    Assertions.assertEquals("AliceAlice", STR.format("${name}${name}", parameters));
    Assertions.assertEquals("8080", STR.format("${nil, port:7}", parameters));
    Assertions.assertEquals("fallback", STR.format("${missing:fallback}", parameters));
    Assertions.assertEquals("", STR.format("${empty:default}", parameters));
    Assertions.assertEquals("${other} $5 \\path", STR.format("${literal}", parameters));
    Assertions.assertEquals("plain", STR.format("plain", parameters));
    Assertions.assertEquals("", STR.format("", parameters));
  }

  @Test
  public void test_format_map_missing() {
    for (var expr : new String[] { "${missing}", "${missing:}", "${missing:   }" }) {
      var ex = Assertions.assertThrows(IllegalArgumentException.class,
          () -> STR.format(expr, Map.<String, Object>of()));
      Assertions.assertEquals("Missing value for expression: '" + expr + "'.", ex.getMessage());
    }
    Assertions.assertEquals("default", STR.format("${missing:default}", (Map<String, Object>) null));
  }

  @Test
  public void test_format_function() {
    Function<String, Object> parameters = expr -> switch (expr) {
    case "${  name  }" -> "Alice";
    case "${nil}" -> null;
    case "${number}" -> 7;
    default -> STR.MISSED_VALUE;
    };
    Assertions.assertEquals("Alice/null/7", STR.format("${  name  }/${nil}/${number}", parameters));
    Assertions.assertThrows(IllegalArgumentException.class, () -> STR.format("${missing}", parameters));
  }

  @Test
  public void test_format_indexed() {
    Assertions.assertEquals("B/A/B", STR.format("${1}/${0}/${1}", "A", "B"));
    Assertions.assertEquals("null", STR.format("${0}", (Object) null));
    Assertions.assertEquals("7", STR.format("${ 0 }", 7));
    Assertions.assertEquals("A", STR.format("${00}", "A"));
    Assertions.assertEquals("plain", STR.format("plain", new Object[0]));
  }

  @Test
  public void test_format_indexed_invalid() {
    for (var expr : new String[] { "${name}", "${0:default}", "${0,1}", "${2147483648}", "${-1}", "${1}" }) {
      Assertions.assertThrows(IllegalArgumentException.class, () -> STR.format(expr, "A"), expr);
    }
  }

  @Test
  public void test_format_invalid_expression() {
    for (var expr : new String[] { "${}", "${sys.}", "${a,}", "prefix ${a", "${a:{b}}", "${a:x,y}" }) {
      Assertions.assertThrows(IllegalArgumentException.class, () -> STR.format(expr, Map.<String, Object>of("a", "A")),
          expr);
    }
  }

  @Test
  public void test_format_null() {
    Assertions.assertNull(STR.format(null, Map.<String, Object>of()));
    Assertions.assertNull(STR.format(null, (Function<String, Object>) expr -> "value"));
    Assertions.assertNull(STR.format(null, "value"));
  }

  @Test
  public void test_fmt() {
    Assertions.assertEquals("A/B/3", STR.fmt("{}/{ }/{}", "A", "B", 3));
    Assertions.assertEquals("null", STR.fmt("{}", (Object) null));
    Assertions.assertEquals("{} $5", STR.fmt("{}", "{} $5"));
    Assertions.assertEquals("plain {name}", STR.fmt("plain {name}", "unused"));
    Assertions.assertEquals("A", STR.fmt("{}", "A", "unused"));
    Assertions.assertEquals("", STR.fmt(""));
    Assertions.assertNull(STR.fmt(null));
  }

  @Test
  public void test_fmt_missing() {
    var ex = Assertions.assertThrows(IllegalArgumentException.class, () -> STR.fmt("{} {}", "A"));
    Assertions.assertEquals("Missing value for parameter at index 1.", ex.getMessage());
  }

  @Test
  public void test_toStringFormat() {
    var format = STR.toStringFormat("before ${  name  } after");
    Assertions.assertEquals("before Alice after", format.format(Map.<String, Object>of("name", "Alice")));
    Assertions.assertEquals("before ${  name  } after", format.format(expr -> expr));
    Assertions.assertThrows(IllegalArgumentException.class, () -> STR.toStringFormat("${bad"));
  }
}
