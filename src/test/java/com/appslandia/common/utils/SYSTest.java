// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.utils;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 *
 * @author Loc Ha
 *
 */
public class SYSTest {
  @Test
  public void test_getProp() {
    var key = "appslandia.test." + UUID.randomUUID();
    var previous = System.getProperty(key);
    try {
      System.setProperty(key, "  value  ");
      Assertions.assertEquals("value", SYS.getProp(key));
      for (var value : new String[] { "", "   ", "\t" }) {
        System.setProperty(key, value);
        Assertions.assertNull(SYS.getProp(key));
      }
      System.clearProperty(key);
      Assertions.assertNull(SYS.getProp(key));
    } finally {
      if (previous == null) {
        System.clearProperty(key);
      } else {
        System.setProperty(key, previous);
      }
    }
  }

  @Test
  public void test_getEnv() {
    var entry = System.getenv().entrySet().stream().filter(e -> !e.getValue().isBlank()).findFirst();
    Assumptions.assumeTrue(entry.isPresent());
    Assertions.assertEquals(entry.get().getValue().strip(), SYS.getEnv(entry.get().getKey()));
  }

  @Test
  public void test_resolve_parameters() {
    var parameters = new HashMap<String, Object>();
    parameters.put("name", "  Alice  ");
    parameters.put("port", 8080);
    parameters.put("empty", "");
    parameters.put("blank", "   ");
    parameters.put("nil", null);
    Assertions.assertEquals("  Alice  ", SYS.resolve("${ name }", parameters));
    Assertions.assertEquals("8080", SYS.resolve("${port}", parameters));
    Assertions.assertEquals("", SYS.resolve("${empty:default}", parameters));
    Assertions.assertEquals("   ", SYS.resolve("${blank:default}", parameters));
    Assertions.assertEquals("8080", SYS.resolve("${nil, missing, port:7}", parameters));
    Assertions.assertNull(SYS.resolve("${Name}", parameters));
    Assertions.assertNull(SYS.resolve("${port}"));
  }

  @Test
  public void test_resolve_default() {
    Assertions.assertEquals("hello world", SYS.resolve("${missing:  hello world  }"));
    Assertions.assertEquals("http://localhost:8080", SYS.resolve("${missing:http://localhost:8080}"));
    Assertions.assertNull(SYS.resolve("${missing}"));
    Assertions.assertNull(SYS.resolve("${missing:}"));
    Assertions.assertNull(SYS.resolve("${missing:   }"));
  }

  @Test
  public void test_resolve_invalid() {
    for (var expr : new String[] { "", "plain", "${}", "${ }", "${sys.}", "${ENV. }", "${a,}", "${,a}", "${a,,b}",
        "${a b}", "${a", "${a:x,y}", "${a:{x}}", "x${a}", "${a}${b}" }) {
      Assertions.assertThrows(IllegalArgumentException.class, () -> SYS.resolve(expr), expr);
    }
  }

  @Test
  public void test_resolve_priority() {
    var key = "appslandia.test." + UUID.randomUUID();
    var previous = System.getProperty(key);
    try {
      System.setProperty(key, "system");
      var parameters = Map.<String, Object>of("param", "parameter", key, "unprefixed");
      Assertions.assertEquals("system", SYS.resolve("${sys." + key + ", param}", parameters));
      Assertions.assertEquals("parameter", SYS.resolve("${param, sys." + key + "}", parameters));
      Assertions.assertEquals("system", SYS.resolve("${SYS." + key + "}", parameters));
      Assertions.assertEquals("unprefixed", SYS.resolve("${" + key + "}", parameters));
      System.setProperty(key, "   ");
      Assertions.assertEquals("parameter", SYS.resolve("${sys." + key + ", param}", parameters));
      Assertions.assertEquals("default", SYS.resolve("${sys." + key + ":default}", parameters));
    } finally {
      if (previous == null) {
        System.clearProperty(key);
      } else {
        System.setProperty(key, previous);
      }
    }
  }

  @Test
  public void test_resolve_priority_env() {
    var entry = System.getenv().entrySet().stream()
        .filter(e -> e.getKey().matches("[a-zA-Z0-9_.-]+") && !e.getValue().isBlank()).findFirst();
    Assumptions.assumeTrue(entry.isPresent());
    var env = "env." + entry.get().getKey();
    var expected = entry.get().getValue().strip();
    var key = "appslandia.test." + UUID.randomUUID();
    var sys = "sys." + key;
    var previous = System.getProperty(key);
    try {
      System.setProperty(key, "system");
      var parameters = Map.<String, Object>of("param", "parameter");
      Assertions.assertEquals(expected, SYS.resolve("${" + env + ", " + sys + ", param}", parameters));
      Assertions.assertEquals("system", SYS.resolve("${" + sys + ", " + env + ", param}", parameters));
      Assertions.assertEquals("parameter", SYS.resolve("${param, " + env + ", " + sys + "}", parameters));
      Assertions.assertEquals("parameter", SYS.resolve("${param, " + sys + ", " + env + "}", parameters));
      Assertions.assertEquals(expected, SYS.resolve("${" + env + ", param, " + sys + "}", parameters));
      Assertions.assertEquals("system", SYS.resolve("${" + sys + ", param, " + env + "}", parameters));
      Assertions.assertEquals(expected, SYS.resolve("${ENV." + entry.get().getKey() + "}"));
    } finally {
      if (previous == null) {
        System.clearProperty(key);
      } else {
        System.setProperty(key, previous);
      }
    }
  }

  @Test
  public void test_resolve_namespace_isolation() {
    var key = "APPSLANDIA_TEST_" + UUID.randomUUID().toString().replace("-", "");
    var parameters = Map.<String, Object>of("sys." + key, "wrong", "env." + key, "wrong", "next", "right");
    Assertions.assertNull(SYS.resolve("${sys." + key + "}", parameters));
    Assertions.assertNull(SYS.resolve("${env." + key + "}", parameters));
    Assertions.assertEquals("right", SYS.resolve("${sys." + key + ", env." + key + ", next}", parameters));
    Assertions.assertEquals("default", SYS.resolve("${env." + key + ":default}", parameters));
  }
}
