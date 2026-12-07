// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.base;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.OffsetTime;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/**
 *
 * @author Loc Ha
 *
 */
public class ValueMapTest {

  private enum Status {
    ACTIVE, INACTIVE
  }

  private static void assertFailedGet(String method, String key, Class<? extends Throwable> cause, Executable action) {
    var ex = Assertions.assertThrows(IllegalStateException.class, action);
    Assertions.assertEquals("Failed to " + method + "('" + key + "')", ex.getMessage());
    if (cause == null) {
      Assertions.assertNull(ex.getCause());
    } else {
      Assertions.assertInstanceOf(cause, ex.getCause());
    }
  }

  @Test
  public void test_getReq() {
    var map = new ValueMap().set("v", 1).set("n", null);
    Assertions.assertEquals(1, map.getReq("v"));
    assertFailedGet("getReq", "n", null, () -> map.getReq("n"));
    assertFailedGet("getReq", "missing", null, () -> map.getReq("missing"));
  }

  @Test
  public void test_getString() {
    var map = new ValueMap().set("v", "123").set("n", null).set("bad", 123);
    Assertions.assertEquals("123", map.getStringReq("v"));
    Assertions.assertEquals("123", map.getString("v"));
    Assertions.assertEquals("123", map.getString("v", "fallback"));
    Assertions.assertNull(map.getString("n"));
    Assertions.assertEquals("fallback", map.getString("n", "fallback"));
    Assertions.assertEquals("fallback", map.getString("bad", "fallback"));
    assertFailedGet("getStringReq", "n", null, () -> map.getStringReq("n"));
    assertFailedGet("getStringReq", "bad", null, () -> map.getStringReq("bad"));
    assertFailedGet("getString", "bad", null, () -> map.getString("bad"));
  }

  @Test
  public void test_getValueMap() {
    var child = new ValueMap().set("id", 1);
    var map = new ValueMap().set("child", child).set("raw", Map.of("id", 2)).set("bad", List.of(1));
    Assertions.assertSame(child, map.getValueMapReq("child"));
    Assertions.assertEquals(2, map.getValueMap("raw").getInt("id"));
    Assertions.assertSame(child, map.getValueMap("child", new ValueMap()));
    Assertions.assertNull(map.getValueMap("missing"));
    Assertions.assertSame(child, map.getValueMap("missing", child));
    Assertions.assertSame(child, map.getValueMap("bad", child));
    assertFailedGet("getValueMapReq", "missing", null, () -> map.getValueMapReq("missing"));
    assertFailedGet("getValueMap", "bad", null, () -> map.getValueMap("bad"));
    assertFailedGet("getValueMapReq", "bad", null, () -> map.getValueMapReq("bad"));
  }

  @Test
  public void test_getBool() {
    var map = new ValueMap().set("v", true).set("n", null).set("bad", "true");
    Assertions.assertEquals(true, map.getBool("v"));
    Assertions.assertEquals(true, map.getBool("v", false));
    Assertions.assertEquals(Boolean.valueOf(true), map.getBoolOpt("v"));
    Assertions.assertEquals(Boolean.valueOf(true), map.getBoolOpt("v", false));
    assertFailedGet("getBool", "n", null, () -> map.getBool("n"));
    assertFailedGet("getBool", "bad", null, () -> map.getBool("bad"));
    assertFailedGet("getBoolOpt", "bad", null, () -> map.getBoolOpt("bad"));
    Assertions.assertNull(map.getBoolOpt("n"));
    Assertions.assertNull(map.getBoolOpt("missing"));
    for (var key : new String[] { "n", "bad", "missing" }) {
      Assertions.assertEquals(false, map.getBool(key, false));
      Assertions.assertEquals(Boolean.valueOf(false), map.getBoolOpt(key, false));
      Assertions.assertNull(map.getBoolOpt(key, null));
    }
  }

  @Test
  public void test_getByte() {
    var map = new ValueMap().set("v", (byte) 12).set("n", null).set("bad", "12");
    Assertions.assertEquals((byte) 12, map.getByte("v"));
    Assertions.assertEquals((byte) 12, map.getByte("v", (byte) 7));
    Assertions.assertEquals(Byte.valueOf((byte) 12), map.getByteOpt("v"));
    Assertions.assertEquals(Byte.valueOf((byte) 12), map.getByteOpt("v", (byte) 7));
    assertFailedGet("getByte", "n", null, () -> map.getByte("n"));
    assertFailedGet("getByte", "bad", null, () -> map.getByte("bad"));
    assertFailedGet("getByteOpt", "bad", null, () -> map.getByteOpt("bad"));
    Assertions.assertNull(map.getByteOpt("n"));
    Assertions.assertNull(map.getByteOpt("missing"));
    for (var key : new String[] { "n", "bad", "missing" }) {
      Assertions.assertEquals((byte) 7, map.getByte(key, (byte) 7));
      Assertions.assertEquals(Byte.valueOf((byte) 7), map.getByteOpt(key, (byte) 7));
      Assertions.assertNull(map.getByteOpt(key, null));
    }
  }

  @Test
  public void test_getByte_conversion() {
    for (var value : new Object[] { (byte) 12, (short) 12, 12, 12L, BigInteger.valueOf(12), new BigDecimal("12.0") }) {
      var map = new ValueMap().set("v", value);
      Assertions.assertEquals((byte) 12, map.getByte("v"));
    }
    for (var value : new Object[] { new BigInteger("128"), new BigDecimal("12.5") }) {
      var map = new ValueMap().set("v", value);
      assertFailedGet("getByte", "v", ArithmeticException.class, () -> map.getByte("v"));
      assertFailedGet("getByteOpt", "v", ArithmeticException.class, () -> map.getByteOpt("v"));
      Assertions.assertEquals((byte) 7, map.getByte("v", (byte) 7));
      Assertions.assertNull(map.getByteOpt("v", null));
    }
    var map = new ValueMap().set("v", 12.0d);
    assertFailedGet("getByte", "v", null, () -> map.getByte("v"));
  }

  @Test
  public void test_getShort() {
    var map = new ValueMap().set("v", (short) 12).set("n", null).set("bad", "12");
    Assertions.assertEquals((short) 12, map.getShort("v"));
    Assertions.assertEquals((short) 12, map.getShort("v", (short) 7));
    Assertions.assertEquals(Short.valueOf((short) 12), map.getShortOpt("v"));
    Assertions.assertEquals(Short.valueOf((short) 12), map.getShortOpt("v", (short) 7));
    assertFailedGet("getShort", "n", null, () -> map.getShort("n"));
    assertFailedGet("getShort", "bad", null, () -> map.getShort("bad"));
    assertFailedGet("getShortOpt", "bad", null, () -> map.getShortOpt("bad"));
    Assertions.assertNull(map.getShortOpt("n"));
    Assertions.assertNull(map.getShortOpt("missing"));
    for (var key : new String[] { "n", "bad", "missing" }) {
      Assertions.assertEquals((short) 7, map.getShort(key, (short) 7));
      Assertions.assertEquals(Short.valueOf((short) 7), map.getShortOpt(key, (short) 7));
      Assertions.assertNull(map.getShortOpt(key, null));
    }
  }

  @Test
  public void test_getShort_conversion() {
    for (var value : new Object[] { (byte) 12, (short) 12, 12, 12L, BigInteger.valueOf(12), new BigDecimal("12.0") }) {
      var map = new ValueMap().set("v", value);
      Assertions.assertEquals((short) 12, map.getShort("v"));
    }
    for (var value : new Object[] { new BigInteger("32768"), new BigDecimal("12.5") }) {
      var map = new ValueMap().set("v", value);
      assertFailedGet("getShort", "v", ArithmeticException.class, () -> map.getShort("v"));
      assertFailedGet("getShortOpt", "v", ArithmeticException.class, () -> map.getShortOpt("v"));
      Assertions.assertEquals((short) 7, map.getShort("v", (short) 7));
      Assertions.assertNull(map.getShortOpt("v", null));
    }
    var map = new ValueMap().set("v", 12.0d);
    assertFailedGet("getShort", "v", null, () -> map.getShort("v"));
  }

  @Test
  public void test_getInt() {
    var map = new ValueMap().set("v", 12).set("n", null).set("bad", "12");
    Assertions.assertEquals(12, map.getInt("v"));
    Assertions.assertEquals(12, map.getInt("v", 7));
    Assertions.assertEquals(Integer.valueOf(12), map.getIntOpt("v"));
    Assertions.assertEquals(Integer.valueOf(12), map.getIntOpt("v", 7));
    assertFailedGet("getInt", "n", null, () -> map.getInt("n"));
    assertFailedGet("getInt", "bad", null, () -> map.getInt("bad"));
    assertFailedGet("getIntOpt", "bad", null, () -> map.getIntOpt("bad"));
    Assertions.assertNull(map.getIntOpt("n"));
    Assertions.assertNull(map.getIntOpt("missing"));
    for (var key : new String[] { "n", "bad", "missing" }) {
      Assertions.assertEquals(7, map.getInt(key, 7));
      Assertions.assertEquals(Integer.valueOf(7), map.getIntOpt(key, 7));
      Assertions.assertNull(map.getIntOpt(key, null));
    }
  }

  @Test
  public void test_getInt_conversion() {
    for (var value : new Object[] { (byte) 12, (short) 12, 12, 12L, BigInteger.valueOf(12), new BigDecimal("12.0") }) {
      var map = new ValueMap().set("v", value);
      Assertions.assertEquals(12, map.getInt("v"));
    }
    for (var value : new Object[] { new BigInteger("2147483648"), new BigDecimal("12.5") }) {
      var map = new ValueMap().set("v", value);
      assertFailedGet("getInt", "v", ArithmeticException.class, () -> map.getInt("v"));
      assertFailedGet("getIntOpt", "v", ArithmeticException.class, () -> map.getIntOpt("v"));
      Assertions.assertEquals(7, map.getInt("v", 7));
      Assertions.assertNull(map.getIntOpt("v", null));
    }
    var map = new ValueMap().set("v", 12.0d);
    assertFailedGet("getInt", "v", null, () -> map.getInt("v"));
  }

  @Test
  public void test_getLong() {
    var map = new ValueMap().set("v", 12L).set("n", null).set("bad", "12");
    Assertions.assertEquals(12L, map.getLong("v"));
    Assertions.assertEquals(12L, map.getLong("v", 7L));
    Assertions.assertEquals(Long.valueOf(12L), map.getLongOpt("v"));
    Assertions.assertEquals(Long.valueOf(12L), map.getLongOpt("v", 7L));
    assertFailedGet("getLong", "n", null, () -> map.getLong("n"));
    assertFailedGet("getLong", "bad", null, () -> map.getLong("bad"));
    assertFailedGet("getLongOpt", "bad", null, () -> map.getLongOpt("bad"));
    Assertions.assertNull(map.getLongOpt("n"));
    Assertions.assertNull(map.getLongOpt("missing"));
    for (var key : new String[] { "n", "bad", "missing" }) {
      Assertions.assertEquals(7L, map.getLong(key, 7L));
      Assertions.assertEquals(Long.valueOf(7L), map.getLongOpt(key, 7L));
      Assertions.assertNull(map.getLongOpt(key, null));
    }
  }

  @Test
  public void test_getLong_conversion() {
    for (var value : new Object[] { (byte) 12, (short) 12, 12, 12L, BigInteger.valueOf(12), new BigDecimal("12.0") }) {
      var map = new ValueMap().set("v", value);
      Assertions.assertEquals(12L, map.getLong("v"));
    }
    for (var value : new Object[] { new BigInteger("9223372036854775808"), new BigDecimal("12.5") }) {
      var map = new ValueMap().set("v", value);
      assertFailedGet("getLong", "v", ArithmeticException.class, () -> map.getLong("v"));
      assertFailedGet("getLongOpt", "v", ArithmeticException.class, () -> map.getLongOpt("v"));
      Assertions.assertEquals(7L, map.getLong("v", 7L));
      Assertions.assertNull(map.getLongOpt("v", null));
    }
    var map = new ValueMap().set("v", 12.0d);
    assertFailedGet("getLong", "v", null, () -> map.getLong("v"));
  }

  @Test
  public void test_getFloat() {
    var map = new ValueMap().set("v", 12.5f).set("n", null).set("bad", "12");
    Assertions.assertEquals(12.5f, map.getFloat("v"));
    Assertions.assertEquals(12.5f, map.getFloat("v", 7.0f));
    Assertions.assertEquals(Float.valueOf(12.5f), map.getFloatOpt("v"));
    Assertions.assertEquals(Float.valueOf(12.5f), map.getFloatOpt("v", 7.0f));
    assertFailedGet("getFloat", "n", null, () -> map.getFloat("n"));
    assertFailedGet("getFloat", "bad", null, () -> map.getFloat("bad"));
    assertFailedGet("getFloatOpt", "bad", null, () -> map.getFloatOpt("bad"));
    Assertions.assertNull(map.getFloatOpt("n"));
    Assertions.assertNull(map.getFloatOpt("missing"));
    for (var key : new String[] { "n", "bad", "missing" }) {
      Assertions.assertEquals(7.0f, map.getFloat(key, 7.0f));
      Assertions.assertEquals(Float.valueOf(7.0f), map.getFloatOpt(key, 7.0f));
      Assertions.assertNull(map.getFloatOpt(key, null));
    }
  }

  @Test
  public void test_getFloat_conversion() {
    for (var value : new Object[] { (byte) 12, (short) 12, 12, 12L, 12.0f, 12.0d, BigInteger.valueOf(12),
        new BigDecimal("12.0") }) {
      var map = new ValueMap().set("v", value);
      Assertions.assertEquals(12.0f, map.getFloat("v"));
    }
  }

  @Test
  public void test_getFloat_non_finite() {
    var map = new ValueMap().set("nan", Float.NaN).set("pos", Float.POSITIVE_INFINITY)
        .set("neg", Float.NEGATIVE_INFINITY).set("overflow", new BigDecimal("1e1000"));
    Assertions.assertTrue(Float.isNaN(map.getFloat("nan")));
    Assertions.assertEquals(Float.POSITIVE_INFINITY, map.getFloat("pos"));
    Assertions.assertEquals(Float.NEGATIVE_INFINITY, map.getFloat("neg"));
    Assertions.assertEquals(Float.POSITIVE_INFINITY, map.getFloat("overflow"));
    for (var key : new String[] { "nan", "pos", "neg", "overflow" }) {
      var expected = map.getFloat(key);
      Assertions.assertEquals(Float.valueOf(expected), map.getFloatOpt(key));
      Assertions.assertEquals(expected, map.getFloat(key, 7.0f));
      Assertions.assertEquals(Float.valueOf(expected), map.getFloatOpt(key, null));
    }
  }

  @Test
  public void test_getDouble() {
    var map = new ValueMap().set("v", 12.5d).set("n", null).set("bad", "12");
    Assertions.assertEquals(12.5d, map.getDouble("v"));
    Assertions.assertEquals(12.5d, map.getDouble("v", 7.0d));
    Assertions.assertEquals(Double.valueOf(12.5d), map.getDoubleOpt("v"));
    Assertions.assertEquals(Double.valueOf(12.5d), map.getDoubleOpt("v", 7.0d));
    assertFailedGet("getDouble", "n", null, () -> map.getDouble("n"));
    assertFailedGet("getDouble", "bad", null, () -> map.getDouble("bad"));
    assertFailedGet("getDoubleOpt", "bad", null, () -> map.getDoubleOpt("bad"));
    Assertions.assertNull(map.getDoubleOpt("n"));
    Assertions.assertNull(map.getDoubleOpt("missing"));
    for (var key : new String[] { "n", "bad", "missing" }) {
      Assertions.assertEquals(7.0d, map.getDouble(key, 7.0d));
      Assertions.assertEquals(Double.valueOf(7.0d), map.getDoubleOpt(key, 7.0d));
      Assertions.assertNull(map.getDoubleOpt(key, null));
    }
  }

  @Test
  public void test_getDouble_conversion() {
    for (var value : new Object[] { (byte) 12, (short) 12, 12, 12L, 12.0f, 12.0d, BigInteger.valueOf(12),
        new BigDecimal("12.0") }) {
      var map = new ValueMap().set("v", value);
      Assertions.assertEquals(12.0d, map.getDouble("v"));
    }
  }

  @Test
  public void test_getDouble_non_finite() {
    var map = new ValueMap().set("nan", Double.NaN).set("pos", Double.POSITIVE_INFINITY)
        .set("neg", Double.NEGATIVE_INFINITY).set("overflow", new BigDecimal("1e1000"));
    Assertions.assertTrue(Double.isNaN(map.getDouble("nan")));
    Assertions.assertEquals(Double.POSITIVE_INFINITY, map.getDouble("pos"));
    Assertions.assertEquals(Double.NEGATIVE_INFINITY, map.getDouble("neg"));
    Assertions.assertEquals(Double.POSITIVE_INFINITY, map.getDouble("overflow"));
    for (var key : new String[] { "nan", "pos", "neg", "overflow" }) {
      var expected = map.getDouble(key);
      Assertions.assertEquals(Double.valueOf(expected), map.getDoubleOpt(key));
      Assertions.assertEquals(expected, map.getDouble(key, 7.0d));
      Assertions.assertEquals(Double.valueOf(expected), map.getDoubleOpt(key, null));
    }
  }

  @Test
  public void test_getDecimal() {
    var expected = new BigDecimal("12.50");
    var fallback = new BigDecimal("0");
    var map = new ValueMap().set("v", expected).set("str", "12.50").set("n", null).set("bad", "invalid");
    Assertions.assertEquals(expected, map.getDecimalReq("v"));
    Assertions.assertEquals(expected, map.getDecimal("v"));
    Assertions.assertEquals(expected, map.getDecimal("v", fallback));
    Assertions.assertNull(map.getDecimal("n"));
    assertFailedGet("getDecimalReq", "n", null, () -> map.getDecimalReq("n"));
    assertFailedGet("getDecimalReq", "bad", null, () -> map.getDecimalReq("bad"));
    assertFailedGet("getDecimal", "bad", null, () -> map.getDecimal("bad"));
    Assertions.assertEquals(fallback, map.getDecimal("bad", fallback));
    Assertions.assertEquals(fallback, map.getDecimal("n", fallback));
    Assertions.assertNull(map.getDecimal("bad", null));
    assertFailedGet("getDecimal", "str", null, () -> map.getDecimal("str"));
  }

  @Test
  public void test_getLocalDate() {
    var expected = LocalDate.parse("2026-11-24");
    var fallback = LocalDate.parse("2020-01-01");
    var map = new ValueMap().set("v", expected).set("str", "2026-11-24").set("n", null).set("bad", "invalid");
    Assertions.assertEquals(expected, map.getLocalDateReq("v"));
    Assertions.assertEquals(expected, map.getLocalDate("v"));
    Assertions.assertEquals(expected, map.getLocalDate("v", fallback));
    Assertions.assertNull(map.getLocalDate("n"));
    assertFailedGet("getLocalDateReq", "n", null, () -> map.getLocalDateReq("n"));
    assertFailedGet("getLocalDateReq", "bad", DateTimeParseException.class, () -> map.getLocalDateReq("bad"));
    assertFailedGet("getLocalDate", "bad", DateTimeParseException.class, () -> map.getLocalDate("bad"));
    Assertions.assertEquals(fallback, map.getLocalDate("bad", fallback));
    Assertions.assertEquals(fallback, map.getLocalDate("n", fallback));
    Assertions.assertNull(map.getLocalDate("bad", null));
    Assertions.assertEquals(expected, map.getLocalDateReq("str"));
    Assertions.assertEquals(expected, map.getLocalDate("str"));
    Assertions.assertEquals(expected, map.getLocalDate("str", fallback));
  }

  @Test
  public void test_getLocalTime() {
    var expected = LocalTime.parse("12:30:00");
    var fallback = LocalTime.parse("00:00:00");
    var map = new ValueMap().set("v", expected).set("str", "12:30:00").set("n", null).set("bad", "invalid");
    Assertions.assertEquals(expected, map.getLocalTimeReq("v"));
    Assertions.assertEquals(expected, map.getLocalTime("v"));
    Assertions.assertEquals(expected, map.getLocalTime("v", fallback));
    Assertions.assertNull(map.getLocalTime("n"));
    assertFailedGet("getLocalTimeReq", "n", null, () -> map.getLocalTimeReq("n"));
    assertFailedGet("getLocalTimeReq", "bad", DateTimeParseException.class, () -> map.getLocalTimeReq("bad"));
    assertFailedGet("getLocalTime", "bad", DateTimeParseException.class, () -> map.getLocalTime("bad"));
    Assertions.assertEquals(fallback, map.getLocalTime("bad", fallback));
    Assertions.assertEquals(fallback, map.getLocalTime("n", fallback));
    Assertions.assertNull(map.getLocalTime("bad", null));
    Assertions.assertEquals(expected, map.getLocalTimeReq("str"));
    Assertions.assertEquals(expected, map.getLocalTime("str"));
    Assertions.assertEquals(expected, map.getLocalTime("str", fallback));
  }

  @Test
  public void test_getLocalDateTime() {
    var expected = LocalDateTime.parse("2026-11-24T12:30:00");
    var fallback = LocalDateTime.parse("2020-01-01T00:00:00");
    var map = new ValueMap().set("v", expected).set("str", "2026-11-24T12:30:00").set("n", null).set("bad", "invalid");
    Assertions.assertEquals(expected, map.getLocalDateTimeReq("v"));
    Assertions.assertEquals(expected, map.getLocalDateTime("v"));
    Assertions.assertEquals(expected, map.getLocalDateTime("v", fallback));
    Assertions.assertNull(map.getLocalDateTime("n"));
    assertFailedGet("getLocalDateTimeReq", "n", null, () -> map.getLocalDateTimeReq("n"));
    assertFailedGet("getLocalDateTimeReq", "bad", DateTimeParseException.class, () -> map.getLocalDateTimeReq("bad"));
    assertFailedGet("getLocalDateTime", "bad", DateTimeParseException.class, () -> map.getLocalDateTime("bad"));
    Assertions.assertEquals(fallback, map.getLocalDateTime("bad", fallback));
    Assertions.assertEquals(fallback, map.getLocalDateTime("n", fallback));
    Assertions.assertNull(map.getLocalDateTime("bad", null));
    Assertions.assertEquals(expected, map.getLocalDateTimeReq("str"));
    Assertions.assertEquals(expected, map.getLocalDateTime("str"));
    Assertions.assertEquals(expected, map.getLocalDateTime("str", fallback));
  }

  @Test
  public void test_getOffsetTime() {
    var expected = OffsetTime.parse("12:30:00-06:00");
    var fallback = OffsetTime.parse("00:00:00Z");
    var map = new ValueMap().set("v", expected).set("str", "12:30:00-06:00").set("n", null).set("bad", "invalid");
    Assertions.assertEquals(expected, map.getOffsetTimeReq("v"));
    Assertions.assertEquals(expected, map.getOffsetTime("v"));
    Assertions.assertEquals(expected, map.getOffsetTime("v", fallback));
    Assertions.assertNull(map.getOffsetTime("n"));
    assertFailedGet("getOffsetTimeReq", "n", null, () -> map.getOffsetTimeReq("n"));
    assertFailedGet("getOffsetTimeReq", "bad", DateTimeParseException.class, () -> map.getOffsetTimeReq("bad"));
    assertFailedGet("getOffsetTime", "bad", DateTimeParseException.class, () -> map.getOffsetTime("bad"));
    Assertions.assertEquals(fallback, map.getOffsetTime("bad", fallback));
    Assertions.assertEquals(fallback, map.getOffsetTime("n", fallback));
    Assertions.assertNull(map.getOffsetTime("bad", null));
    Assertions.assertEquals(expected, map.getOffsetTimeReq("str"));
    Assertions.assertEquals(expected, map.getOffsetTime("str"));
    Assertions.assertEquals(expected, map.getOffsetTime("str", fallback));
  }

  @Test
  public void test_getOffsetDateTime() {
    var expected = OffsetDateTime.parse("2026-11-24T12:30:00-06:00");
    var fallback = OffsetDateTime.parse("2020-01-01T00:00:00Z");
    var map = new ValueMap().set("v", expected).set("str", "2026-11-24T12:30:00-06:00").set("n", null).set("bad",
        "invalid");
    Assertions.assertEquals(expected, map.getOffsetDateTimeReq("v"));
    Assertions.assertEquals(expected, map.getOffsetDateTime("v"));
    Assertions.assertEquals(expected, map.getOffsetDateTime("v", fallback));
    Assertions.assertNull(map.getOffsetDateTime("n"));
    assertFailedGet("getOffsetDateTimeReq", "n", null, () -> map.getOffsetDateTimeReq("n"));
    assertFailedGet("getOffsetDateTimeReq", "bad", DateTimeParseException.class, () -> map.getOffsetDateTimeReq("bad"));
    assertFailedGet("getOffsetDateTime", "bad", DateTimeParseException.class, () -> map.getOffsetDateTime("bad"));
    Assertions.assertEquals(fallback, map.getOffsetDateTime("bad", fallback));
    Assertions.assertEquals(fallback, map.getOffsetDateTime("n", fallback));
    Assertions.assertNull(map.getOffsetDateTime("bad", null));
    Assertions.assertEquals(expected, map.getOffsetDateTimeReq("str"));
    Assertions.assertEquals(expected, map.getOffsetDateTime("str"));
    Assertions.assertEquals(expected, map.getOffsetDateTime("str", fallback));
  }

  @Test
  public void test_getYearMonth() {
    var expected = YearMonth.parse("2026-11");
    var fallback = YearMonth.parse("2020-01");
    var map = new ValueMap().set("v", expected).set("str", "2026-11").set("n", null).set("bad", "invalid");
    Assertions.assertEquals(expected, map.getYearMonthReq("v"));
    Assertions.assertEquals(expected, map.getYearMonth("v"));
    Assertions.assertEquals(expected, map.getYearMonth("v", fallback));
    Assertions.assertNull(map.getYearMonth("n"));
    assertFailedGet("getYearMonthReq", "n", null, () -> map.getYearMonthReq("n"));
    assertFailedGet("getYearMonthReq", "bad", DateTimeParseException.class, () -> map.getYearMonthReq("bad"));
    assertFailedGet("getYearMonth", "bad", DateTimeParseException.class, () -> map.getYearMonth("bad"));
    Assertions.assertEquals(fallback, map.getYearMonth("bad", fallback));
    Assertions.assertEquals(fallback, map.getYearMonth("n", fallback));
    Assertions.assertNull(map.getYearMonth("bad", null));
    Assertions.assertEquals(expected, map.getYearMonthReq("str"));
    Assertions.assertEquals(expected, map.getYearMonth("str"));
    Assertions.assertEquals(expected, map.getYearMonth("str", fallback));
  }

  @Test
  public void test_getInstant() {
    var expected = Instant.parse("2026-11-24T12:30:00Z");
    var fallback = Instant.parse("2020-01-01T00:00:00Z");
    var map = new ValueMap().set("v", expected).set("str", "2026-11-24T12:30:00Z").set("n", null).set("bad", "invalid");
    Assertions.assertEquals(expected, map.getInstantReq("v"));
    Assertions.assertEquals(expected, map.getInstant("v"));
    Assertions.assertEquals(expected, map.getInstant("v", fallback));
    Assertions.assertNull(map.getInstant("n"));
    assertFailedGet("getInstantReq", "n", null, () -> map.getInstantReq("n"));
    assertFailedGet("getInstantReq", "bad", DateTimeParseException.class, () -> map.getInstantReq("bad"));
    assertFailedGet("getInstant", "bad", DateTimeParseException.class, () -> map.getInstant("bad"));
    Assertions.assertEquals(fallback, map.getInstant("bad", fallback));
    Assertions.assertEquals(fallback, map.getInstant("n", fallback));
    Assertions.assertNull(map.getInstant("bad", null));
    Assertions.assertEquals(expected, map.getInstantReq("str"));
    Assertions.assertEquals(expected, map.getInstant("str"));
    Assertions.assertEquals(expected, map.getInstant("str", fallback));
  }

  @Test
  public void test_getDuration() {
    var expected = Duration.parse("PT5M");
    var fallback = Duration.parse("PT1S");
    var map = new ValueMap().set("v", expected).set("str", "PT5M").set("n", null).set("bad", "invalid");
    Assertions.assertEquals(expected, map.getDurationReq("v"));
    Assertions.assertEquals(expected, map.getDuration("v"));
    Assertions.assertEquals(expected, map.getDuration("v", fallback));
    Assertions.assertNull(map.getDuration("n"));
    assertFailedGet("getDurationReq", "n", null, () -> map.getDurationReq("n"));
    assertFailedGet("getDurationReq", "bad", DateTimeParseException.class, () -> map.getDurationReq("bad"));
    assertFailedGet("getDuration", "bad", DateTimeParseException.class, () -> map.getDuration("bad"));
    Assertions.assertEquals(fallback, map.getDuration("bad", fallback));
    Assertions.assertEquals(fallback, map.getDuration("n", fallback));
    Assertions.assertNull(map.getDuration("bad", null));
    Assertions.assertEquals(expected, map.getDurationReq("str"));
    Assertions.assertEquals(expected, map.getDuration("str"));
    Assertions.assertEquals(expected, map.getDuration("str", fallback));
  }

  @Test
  public void test_getUUID() {
    var expected = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
    var fallback = UUID.fromString("00000000-0000-0000-0000-000000000000");
    var map = new ValueMap().set("v", expected).set("str", "123e4567-e89b-12d3-a456-426614174000").set("n", null)
        .set("bad", "invalid");
    Assertions.assertEquals(expected, map.getUUIDReq("v"));
    Assertions.assertEquals(expected, map.getUUID("v"));
    Assertions.assertEquals(expected, map.getUUID("v", fallback));
    Assertions.assertNull(map.getUUID("n"));
    assertFailedGet("getUUIDReq", "n", null, () -> map.getUUIDReq("n"));
    assertFailedGet("getUUIDReq", "bad", IllegalArgumentException.class, () -> map.getUUIDReq("bad"));
    assertFailedGet("getUUID", "bad", IllegalArgumentException.class, () -> map.getUUID("bad"));
    Assertions.assertEquals(fallback, map.getUUID("bad", fallback));
    Assertions.assertEquals(fallback, map.getUUID("n", fallback));
    Assertions.assertNull(map.getUUID("bad", null));
    Assertions.assertEquals(expected, map.getUUIDReq("str"));
    Assertions.assertEquals(expected, map.getUUID("str"));
    Assertions.assertEquals(expected, map.getUUID("str", fallback));
  }

  @Test
  public void test_getDecimal_non_finite() {
    for (var value : new Object[] { Float.NaN, Float.POSITIVE_INFINITY, Double.NaN, Double.NEGATIVE_INFINITY }) {
      var map = new ValueMap().set("v", value);
      assertFailedGet("getDecimalReq", "v", NumberFormatException.class, () -> map.getDecimalReq("v"));
      assertFailedGet("getDecimal", "v", NumberFormatException.class, () -> map.getDecimal("v"));
      Assertions.assertEquals(BigDecimal.ZERO, map.getDecimal("v", BigDecimal.ZERO));
      Assertions.assertNull(map.getDecimal("v", null));
    }
  }

  @Test
  public void test_getEnum() {
    var map = new ValueMap().set("v", Status.ACTIVE).set("str", "ACTIVE").set("bad", 1);
    Assertions.assertEquals(Status.ACTIVE, map.getEnumReq("v", Status.class));
    Assertions.assertEquals(Status.ACTIVE, map.getEnum("str", Status.class));
    Assertions.assertEquals(Status.ACTIVE, map.getEnum("str", Status.class, Status.INACTIVE));
    Assertions.assertNull(map.getEnum("missing", Status.class));
    assertFailedGet("getEnumReq", "missing", null, () -> map.getEnumReq("missing", Status.class));
    assertFailedGet("getEnum", "bad", null, () -> map.getEnum("bad", Status.class));
    Assertions.assertEquals(Status.INACTIVE, map.getEnum("bad", Status.class, Status.INACTIVE));
    Assertions.assertEquals(Status.INACTIVE, map.getEnum("missing", Status.class, Status.INACTIVE));
  }

  @Test
  public void test_set() {
    var map = new ValueMap();
    Assertions.assertSame(map, map.set("v", 1));
    Assertions.assertEquals(1, map.get("v"));
    map.set("v", null);
    Assertions.assertTrue(map.containsKey("v"));
    Assertions.assertNull(map.get("v"));
    Assertions.assertThrows(IllegalArgumentException.class, () -> map.set("bad", new Object()));
    Assertions.assertThrows(IllegalArgumentException.class, () -> map.set("bad", List.of(new Object())));
    Assertions.assertThrows(IllegalArgumentException.class, () -> map.set("bad", Map.of(1, "v")));
  }

  @Test
  public void test_constructor() {
    var backing = new LinkedHashMap<String, Object>();
    backing.put("v", 1);
    var map = new ValueMap(backing);
    Assertions.assertEquals(1, map.getInt("v"));
    Assertions.assertThrows(IllegalArgumentException.class, () -> new ValueMap(Map.of("bad", new Object())));
  }

  @Test
  public void test_put() {
    var map = new ValueMap();
    Assertions.assertNull(map.put("v", 1));
    Assertions.assertEquals(1, map.put("v", 2));
    Assertions.assertEquals(2, map.putIfAbsent("v", 3));
    Assertions.assertNull(map.putIfAbsent("new", 4));
    Assertions.assertThrows(IllegalArgumentException.class, () -> map.put("bad", new Object()));
    Assertions.assertThrows(IllegalArgumentException.class, () -> map.putIfAbsent("bad", new Object()));
  }

  @Test
  public void test_putAll() {
    var map = new ValueMap();
    map.putAll(Map.of("v", 1, "nested", List.of(Map.of("id", 2))));
    Assertions.assertEquals(1, map.getInt("v"));
    var invalid = new LinkedHashMap<String, Object>();
    invalid.put("new", 2);
    invalid.put("bad", new Object());
    Assertions.assertThrows(IllegalArgumentException.class, () -> map.putAll(invalid));
    Assertions.assertFalse(map.containsKey("new"));
  }

  @Test
  public void test_unsupported() {
    var map = new ValueMap().set("v", 1);
    Assertions.assertThrows(UnsupportedOperationException.class, () -> map.compute("v", (k, v) -> 2));
    Assertions.assertThrows(UnsupportedOperationException.class, () -> map.computeIfAbsent("v", k -> 2));
    Assertions.assertThrows(UnsupportedOperationException.class, () -> map.computeIfPresent("v", (k, v) -> 2));
    Assertions.assertThrows(UnsupportedOperationException.class, () -> map.merge("v", 2, (a, b) -> b));
    Assertions.assertThrows(UnsupportedOperationException.class, () -> map.replace("v", 2));
    Assertions.assertThrows(UnsupportedOperationException.class, () -> map.replace("v", 1, 2));
    Assertions.assertThrows(UnsupportedOperationException.class, () -> map.replaceAll((k, v) -> 2));
    Assertions.assertThrows(UnsupportedOperationException.class, () -> map.remove("v", 1));
    Assertions.assertEquals(1, map.getInt("v"));
  }
}
