// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.base;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 *
 * @author Loc Ha
 *
 */
public class ConfigTest {
  private enum Status {
    ACTIVE, INACTIVE
  }

  @Test
  public void test_getString() {
    var cfg = new SimpleConfig().set("name", " Alice ").set("blank", "   ");
    Assertions.assertEquals("Alice", cfg.getString("name"));
    Assertions.assertEquals("Alice", cfg.getStringReq("name"));
    Assertions.assertEquals("Alice", cfg.getString("name", "fallback"));
    Assertions.assertNull(cfg.getString("blank"));
    Assertions.assertNull(cfg.getString("missing"));
    Assertions.assertEquals("fallback", cfg.getString("missing", "fallback"));
    Assertions.assertThrows(IllegalStateException.class, () -> cfg.getStringReq("missing"));
  }

  @Test
  public void test_getStringArray() {
    var cfg = new SimpleConfig().set("items", "a, , b,, c").set("empty", ", ,");
    Assertions.assertArrayEquals(new String[] { "a", "b", "c" }, cfg.getStringArray("items"));
    Assertions.assertArrayEquals(new String[] { "a", "b", "c" }, cfg.getStringArrayReq("items"));
    Assertions.assertArrayEquals(new String[0], cfg.getStringArray("empty"));
    Assertions.assertArrayEquals(new String[0], cfg.getStringArray("missing"));
    Assertions.assertThrows(IllegalStateException.class, () -> cfg.getStringArrayReq("empty"));
    Assertions.assertThrows(IllegalStateException.class, () -> cfg.getStringArrayReq("missing"));
  }

  @Test
  public void test_apply_toProperties() {
    var cfg = new SimpleConfig().set("app.name", "Alice").set("app.empty", " ").set("other", "x");
    var keys = new HashSet<String>();
    cfg.apply(key -> key.startsWith("app."), keys::add);
    Assertions.assertEquals(Set.of("app.name", "app.empty"), keys);
    var props = cfg.toProperties(key -> key.startsWith("app."));
    Assertions.assertEquals(2, props.size());
    Assertions.assertEquals("Alice", props.getProperty("app.name"));
    Assertions.assertEquals("", props.getProperty("app.empty"));
    Assertions.assertNull(props.getProperty("other"));
  }

  @Test
  public void test_getValue() {
    var cfg = new SimpleConfig().set("number", 12);
    Assertions.assertEquals(Integer.valueOf(12), cfg.getValue("number", Integer::valueOf));
    Assertions.assertEquals("missing", cfg.getValue("absent", value -> value == null ? "missing" : value));
  }

  @Test
  public void test_getBool() {
    var cfg = new SimpleConfig().set("value", "true");
    Assertions.assertEquals(true, cfg.getBool("value"));
    Assertions.assertEquals(true, cfg.getBool("value", false));
    Assertions.assertEquals(Boolean.valueOf(true), cfg.getBoolOpt("value"));
    Assertions.assertEquals(Boolean.valueOf(true), cfg.getBoolOpt("value", false));
  }

  @Test
  public void test_getBool_missing() {
    var cfg = new SimpleConfig();
    Assertions.assertThrows(IllegalStateException.class, () -> cfg.getBool("missing"));
    Assertions.assertEquals(false, cfg.getBool("missing", false));
    Assertions.assertNull(cfg.getBoolOpt("missing"));
    Assertions.assertNull(cfg.getBoolOpt("missing", null));
    Assertions.assertEquals(Boolean.valueOf(false), cfg.getBoolOpt("missing", false));
  }

  @Test
  public void test_getBool_invalid() {
    var cfg = new SimpleConfig().set("value", "invalid");
    Assertions.assertThrows(IllegalStateException.class, () -> cfg.getBool("value"));
    Assertions.assertThrows(IllegalStateException.class, () -> cfg.getBoolOpt("value"));
    Assertions.assertEquals(false, cfg.getBool("value", false));
    Assertions.assertEquals(Boolean.valueOf(false), cfg.getBoolOpt("value", false));
    Assertions.assertNull(cfg.getBoolOpt("value", null));
  }

  @Test
  public void test_getInt() {
    var cfg = new SimpleConfig().set("value", "12");
    Assertions.assertEquals(12, cfg.getInt("value"));
    Assertions.assertEquals(12, cfg.getInt("value", 7));
    Assertions.assertEquals(Integer.valueOf(12), cfg.getIntOpt("value"));
    Assertions.assertEquals(Integer.valueOf(12), cfg.getIntOpt("value", 7));
  }

  @Test
  public void test_getInt_missing() {
    var cfg = new SimpleConfig();
    Assertions.assertThrows(IllegalStateException.class, () -> cfg.getInt("missing"));
    Assertions.assertEquals(7, cfg.getInt("missing", 7));
    Assertions.assertNull(cfg.getIntOpt("missing"));
    Assertions.assertNull(cfg.getIntOpt("missing", null));
    Assertions.assertEquals(Integer.valueOf(7), cfg.getIntOpt("missing", 7));
  }

  @Test
  public void test_getInt_invalid() {
    var cfg = new SimpleConfig().set("value", "12.5");
    Assertions.assertThrows(IllegalStateException.class, () -> cfg.getInt("value"));
    Assertions.assertThrows(IllegalStateException.class, () -> cfg.getIntOpt("value"));
    Assertions.assertEquals(7, cfg.getInt("value", 7));
    Assertions.assertEquals(Integer.valueOf(7), cfg.getIntOpt("value", 7));
    Assertions.assertNull(cfg.getIntOpt("value", null));
  }

  @Test
  public void test_getLong() {
    var cfg = new SimpleConfig().set("value", "9223372036854775807");
    Assertions.assertEquals(Long.MAX_VALUE, cfg.getLong("value"));
    Assertions.assertEquals(Long.MAX_VALUE, cfg.getLong("value", 7L));
    Assertions.assertEquals(Long.valueOf(Long.MAX_VALUE), cfg.getLongOpt("value"));
    Assertions.assertEquals(Long.valueOf(Long.MAX_VALUE), cfg.getLongOpt("value", 7L));
  }

  @Test
  public void test_getLong_missing() {
    var cfg = new SimpleConfig();
    Assertions.assertThrows(IllegalStateException.class, () -> cfg.getLong("missing"));
    Assertions.assertEquals(7L, cfg.getLong("missing", 7L));
    Assertions.assertNull(cfg.getLongOpt("missing"));
    Assertions.assertNull(cfg.getLongOpt("missing", null));
    Assertions.assertEquals(Long.valueOf(7L), cfg.getLongOpt("missing", 7L));
  }

  @Test
  public void test_getLong_invalid() {
    var cfg = new SimpleConfig().set("value", "9223372036854775808");
    Assertions.assertThrows(IllegalStateException.class, () -> cfg.getLong("value"));
    Assertions.assertThrows(IllegalStateException.class, () -> cfg.getLongOpt("value"));
    Assertions.assertEquals(7L, cfg.getLong("value", 7L));
    Assertions.assertEquals(Long.valueOf(7L), cfg.getLongOpt("value", 7L));
    Assertions.assertNull(cfg.getLongOpt("value", null));
  }

  @Test
  public void test_getDouble() {
    var cfg = new SimpleConfig().set("value", "12.5");
    Assertions.assertEquals(12.5d, cfg.getDouble("value"));
    Assertions.assertEquals(12.5d, cfg.getDouble("value", 7d));
    Assertions.assertEquals(Double.valueOf(12.5d), cfg.getDoubleOpt("value"));
    Assertions.assertEquals(Double.valueOf(12.5d), cfg.getDoubleOpt("value", 7d));
  }

  @Test
  public void test_getDouble_missing() {
    var cfg = new SimpleConfig();
    Assertions.assertThrows(IllegalStateException.class, () -> cfg.getDouble("missing"));
    Assertions.assertEquals(7d, cfg.getDouble("missing", 7d));
    Assertions.assertNull(cfg.getDoubleOpt("missing"));
    Assertions.assertNull(cfg.getDoubleOpt("missing", null));
    Assertions.assertEquals(Double.valueOf(7d), cfg.getDoubleOpt("missing", 7d));
  }

  @Test
  public void test_getDouble_invalid() {
    var cfg = new SimpleConfig().set("value", "invalid");
    Assertions.assertThrows(IllegalStateException.class, () -> cfg.getDouble("value"));
    Assertions.assertThrows(IllegalStateException.class, () -> cfg.getDoubleOpt("value"));
    Assertions.assertEquals(7d, cfg.getDouble("value", 7d));
    Assertions.assertEquals(Double.valueOf(7d), cfg.getDoubleOpt("value", 7d));
    Assertions.assertNull(cfg.getDoubleOpt("value", null));
  }

  @Test
  public void test_getDecimal() {
    var cfg = new SimpleConfig().set("value", "123.450");
    var expected = new BigDecimal("123.450");
    Assertions.assertEquals(expected, cfg.getDecimalReq("value"));
    Assertions.assertEquals(expected, cfg.getDecimal("value"));
    Assertions.assertEquals(expected, cfg.getDecimal("value", BigDecimal.ZERO));
  }

  @Test
  public void test_getDecimal_missing() {
    var cfg = new SimpleConfig();
    Assertions.assertThrows(IllegalStateException.class, () -> cfg.getDecimalReq("missing"));
    Assertions.assertNull(cfg.getDecimal("missing"));
    Assertions.assertEquals(BigDecimal.ZERO, cfg.getDecimal("missing", BigDecimal.ZERO));
    Assertions.assertNull(cfg.getDecimal("missing", null));
  }

  @Test
  public void test_getDecimal_invalid() {
    var cfg = new SimpleConfig().set("value", "invalid");
    Assertions.assertThrows(IllegalStateException.class, () -> cfg.getDecimalReq("value"));
    Assertions.assertThrows(IllegalStateException.class, () -> cfg.getDecimal("value"));
    Assertions.assertEquals(BigDecimal.ZERO, cfg.getDecimal("value", BigDecimal.ZERO));
    Assertions.assertNull(cfg.getDecimal("value", null));
  }

  @Test
  public void test_getDuration() {
    var cfg = new SimpleConfig().set("value", "PT1H30M");
    var expected = Duration.ofMinutes(90);
    Assertions.assertEquals(expected, cfg.getDurationReq("value"));
    Assertions.assertEquals(expected, cfg.getDuration("value"));
    Assertions.assertEquals(expected, cfg.getDuration("value", Duration.ZERO));
  }

  @Test
  public void test_getDuration_missing() {
    var cfg = new SimpleConfig();
    Assertions.assertThrows(IllegalStateException.class, () -> cfg.getDurationReq("missing"));
    Assertions.assertNull(cfg.getDuration("missing"));
    Assertions.assertEquals(Duration.ZERO, cfg.getDuration("missing", Duration.ZERO));
    Assertions.assertNull(cfg.getDuration("missing", null));
  }

  @Test
  public void test_getDuration_invalid() {
    var cfg = new SimpleConfig().set("value", "invalid");
    Assertions.assertThrows(IllegalStateException.class, () -> cfg.getDurationReq("value"));
    Assertions.assertThrows(IllegalStateException.class, () -> cfg.getDuration("value"));
    Assertions.assertEquals(Duration.ZERO, cfg.getDuration("value", Duration.ZERO));
    Assertions.assertNull(cfg.getDuration("value", null));
  }

  @Test
  public void test_getEnum() {
    var cfg = new SimpleConfig().set("status", "active").set("invalid", "unknown");
    Assertions.assertEquals(Status.ACTIVE, cfg.getEnumReq("status", Status.class));
    Assertions.assertEquals(Status.ACTIVE, cfg.getEnum("status", Status.class));
    Assertions.assertEquals(Status.ACTIVE, cfg.getEnum("status", Status.class, Status.INACTIVE));
    Assertions.assertNull(cfg.getEnum("missing", Status.class));
    Assertions.assertThrows(IllegalStateException.class, () -> cfg.getEnumReq("missing", Status.class));
    Assertions.assertThrows(IllegalStateException.class, () -> cfg.getEnumReq("invalid", Status.class));
    Assertions.assertThrows(IllegalStateException.class, () -> cfg.getEnum("invalid", Status.class));
    Assertions.assertEquals(Status.INACTIVE, cfg.getEnum("invalid", Status.class, Status.INACTIVE));
    Assertions.assertEquals(Status.INACTIVE, cfg.getEnum("missing", Status.class, Status.INACTIVE));
    Assertions.assertNull(cfg.getEnum("invalid", Status.class, null));
    Assertions.assertNull(cfg.getEnum("missing", Status.class, null));
  }

  @Test
  public void test_resolve() {
    var cfg = new SimpleConfig().set("host", "localhost").set("url", "http://${host}:${port:8080}");
    Assertions.assertEquals("http://localhost:8080", cfg.resolve("url"));
    Assertions.assertEquals("localhost", cfg.resolve("host"));
    Assertions.assertNull(cfg.resolve("missing"));
    Assertions.assertNull(cfg.resolve("missing", Map.<String, Object>of("missing", "fallback")));
  }

  @Test
  public void test_resolve_fallback() {
    var cfg = new SimpleConfig().set("host", "localhost").set("url", "${host}:${port:8080}");
    var fallbackConfigValues = Map.<String, Object>of("host", "ignored", "port", 9090);
    Assertions.assertEquals("localhost:9090", cfg.resolve("url", fallbackConfigValues));
    Assertions.assertEquals("localhost:8080", cfg.resolve("url"));
    cfg.set("host", " ");
    Assertions.assertEquals("ignored:9090", cfg.resolve("url", fallbackConfigValues));
  }

  @Test
  public void test_resolve_recursive() {
    var cfg = new SimpleConfig().set("host", "localhost").set("base", "http://${host}:${port:8080}").set("url",
        "${base}/api/${host}");
    Assertions.assertEquals("http://localhost:8080/api/localhost", cfg.resolve("url"));
    Assertions.assertEquals("http://localhost:9090/api/localhost",
        cfg.resolve("url", Map.<String, Object>of("port", 9090, "host", "ignored")));
  }

  @Test
  public void test_resolve_repeated() {
    var cfg = new SimpleConfig().set("a", "value").set("b", "${a}").set("c", "${a}").set("result",
        "${b}/${c}/${a}/${a}");
    Assertions.assertEquals("value/value/value/value", cfg.resolve("result"));
    Assertions.assertEquals("value/value/value/value", cfg.resolve("result"));
  }

  @Test
  public void test_resolve_circular() {
    var cfg = new SimpleConfig().set("a", "${b}").set("b", "${c}").set("c", "${a}");
    var ex = Assertions.assertThrows(IllegalStateException.class, () -> cfg.resolve("a"));
    Assertions.assertEquals("Configuration resolution depth exceeded (possible circular reference).", ex.getMessage());
    cfg.set("c", "fixed");
    Assertions.assertEquals("fixed", cfg.resolve("a"));
  }

  @Test
  public void test_resolve_self_reference() {
    var cfg = new SimpleConfig().set("a", "${a:default}");
    var ex = Assertions.assertThrows(IllegalStateException.class,
        () -> cfg.resolve("a", Map.<String, Object>of("a", "fallback")));
    Assertions.assertEquals("Configuration resolution depth exceeded (possible circular reference).", ex.getMessage());
  }

  @Test
  public void test_resolve_invalid() {
    var cfg = new SimpleConfig().set("bad", "${}").set("missing", "${unknown}").set("nested", "${bad:default}");
    for (var key : new String[] { "bad", "missing" }) {
      var ex = Assertions.assertThrows(IllegalStateException.class, () -> cfg.resolve(key));
      Assertions.assertEquals("Failed to resolve configuration key '" + key + "'.", ex.getMessage());
      Assertions.assertTrue(ex.getCause() instanceof IllegalArgumentException);
    }
    Assertions.assertThrows(IllegalStateException.class, () -> cfg.resolve("nested"));
  }

  @Test
  public void test_resolve_indexed() {
    var cfg = new SimpleConfig().set("message", "${1}/${0}/${1}").set("bad", "${name}");
    Assertions.assertEquals("B/A/B", cfg.resolve("message", "A", "B"));
    Assertions.assertNull(cfg.resolve("missing", "A"));
    Assertions.assertThrows(IllegalStateException.class, () -> cfg.resolve("message", "A"));
    var ex = Assertions.assertThrows(IllegalStateException.class, () -> cfg.resolve("bad", "A"));
    Assertions.assertEquals("Failed to resolve configuration key 'bad'.", ex.getMessage());
    Assertions.assertTrue(ex.getCause() instanceof IllegalArgumentException);
  }

  @Test
  public void test_resolve_fallback_literal() {
    var cfg = new SimpleConfig().set("value", "${missing:default}");
    Assertions.assertEquals("  value  ", cfg.resolve("value", Map.<String, Object>of("missing", "  value  ")));
    Assertions.assertEquals("", cfg.resolve("value", Map.<String, Object>of("missing", "")));
    Assertions.assertEquals("${other}", cfg.resolve("value", Map.<String, Object>of("missing", "${other}")));
  }

  @Test
  public void test_resolve_namespace_priority() {
    var key = "appslandia.test." + UUID.randomUUID();
    var previous = System.getProperty(key);
    try {
      System.setProperty(key, "system");
      var cfg = new SimpleConfig().set("name", "config").set("sysFirst", "${sys." + key + ", name}")
          .set("configFirst", "${name, sys." + key + "}").set("sysOnly", "${sys." + key + ":default}")
          .set("sys." + key, "ignored");
      var fallbackConfigValues = Map.<String, Object>of("name", "fallback", "sys." + key, "ignored");
      Assertions.assertEquals("system", cfg.resolve("sysFirst", fallbackConfigValues));
      Assertions.assertEquals("config", cfg.resolve("configFirst", fallbackConfigValues));
      System.clearProperty(key);
      Assertions.assertEquals("default", cfg.resolve("sysOnly", fallbackConfigValues));
    } finally {
      if (previous == null) {
        System.clearProperty(key);
      } else {
        System.setProperty(key, previous);
      }
    }
  }
}
