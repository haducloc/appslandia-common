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
public class StringFormatTest {
  @Test
  public void test_format_map() {
    var parameters = new HashMap<String, Object>();
    parameters.put("name", "Alice");
    parameters.put("port", 8080);
    parameters.put("nil", null);
    parameters.put("empty", "");
    parameters.put("literal", "${other} $5 \\path");
    Assertions.assertEquals("Hello Alice:8080", STR.toStringFormat("Hello ${name}:${port}").format(parameters));
    Assertions.assertEquals("AliceAlice", STR.toStringFormat("${name}${name}").format(parameters));
    Assertions.assertEquals("8080", STR.toStringFormat("${nil, port:7}").format(parameters));
    Assertions.assertEquals("fallback", STR.toStringFormat("${missing:fallback}").format(parameters));
    Assertions.assertEquals("", STR.toStringFormat("${empty:default}").format(parameters));
    Assertions.assertEquals("${other} $5 \\path", STR.toStringFormat("${literal}").format(parameters));
    Assertions.assertEquals("plain", STR.toStringFormat("plain").format(parameters));
    Assertions.assertEquals("", STR.toStringFormat("").format(parameters));
  }

  @Test
  public void test_format_map_missing() {
    for (var expr : new String[] { "${missing}", "${missing:}", "${missing:   }" }) {
      var ex = Assertions.assertThrows(IllegalArgumentException.class,
          () -> STR.toStringFormat(expr).format(Map.<String, Object>of()));
      Assertions.assertEquals("Missing value for expression: '" + expr + "'.", ex.getMessage());
    }
    Assertions.assertEquals("default", STR.toStringFormat("${missing:default}").format((Map<String, Object>) null));
  }

  @Test
  public void test_format_function() {
    Function<String, Object> parameters = expr -> switch (expr) {
    case "${  name  }" -> "Alice";
    case "${nil}" -> null;
    case "${number}" -> 7;
    default -> STR.MISSED_VALUE;
    };
    Assertions.assertEquals("Alice/null/7", STR.toStringFormat("${  name  }/${nil}/${number}").format(parameters));
    Assertions.assertThrows(IllegalArgumentException.class, () -> STR.toStringFormat("${missing}").format(parameters));
  }

  @Test
  public void test_format_indexed() {
    Assertions.assertEquals("B/A/B", STR.toStringFormat("${1}/${0}/${1}").format("A", "B"));
    Assertions.assertEquals("null", STR.toStringFormat("${0}").format((Object) null));
    Assertions.assertEquals("7", STR.toStringFormat("${ 0 }").format(7));
    Assertions.assertEquals("A", STR.toStringFormat("${00}").format("A"));
    Assertions.assertEquals("plain", STR.toStringFormat("plain").format(new Object[0]));
  }

  @Test
  public void test_format_indexed_invalid() {
    for (var expr : new String[] { "${name}", "${0:default}", "${0,1}", "${2147483648}", "${-1}", "${1}" }) {
      Assertions.assertThrows(IllegalArgumentException.class, () -> STR.toStringFormat(expr).format("A"), expr);
    }
  }

  @Test
  public void test_format_invalid_expression() {
    for (var expr : new String[] { "${}", "${sys.}", "${a,}", "prefix ${a", "${a:{b}}", "${a:x,y}" }) {
      Assertions.assertThrows(IllegalArgumentException.class,
          () -> STR.toStringFormat(expr).format(Map.<String, Object>of("a", "A")), expr);
    }
  }

  @Test
  public void test_format_reuse() {
    var format = STR.toStringFormat("${name}/${name}");
    Assertions.assertEquals("Alice/Alice", format.format(Map.<String, Object>of("name", "Alice")));
    Assertions.assertEquals("Bob/Bob", format.format(Map.<String, Object>of("name", "Bob")));
  }

  @Test
  public void test_format_append() {
    var format = STR.toStringFormat("${x}!");
    var out = new StringBuilder("prefix:");
    format.format(expr -> "value", out);
    Assertions.assertEquals("prefix:value!", out.toString());
  }

  @Test
  public void test_format_direct_equivalence() {
    var parameters = Map.<String, Object>of("a", "A", "b", 2);
    for (var text : new String[] { "", "plain", "${a}", "${a}${b}", "x${ a }y${missing: default }z" }) {
      Assertions.assertEquals(STR.format(text, parameters), STR.toStringFormat(text).format(parameters));
    }
  }
}
