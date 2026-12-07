// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.data;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.OffsetTime;
import java.time.YearMonth;
import java.util.UUID;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/**
 *
 * @author Loc Ha
 *
 */
public class DataRecordTest {
  private enum Status {
    ACTIVE, INACTIVE
  }

  @Test
  public void test_set() {
    var record = new DataRecord();
    Assertions.assertSame(record, record.set("ID", 123));
    Assertions.assertEquals(Integer.valueOf(123), record.get("id"));
    Assertions.assertSame(record, record.set("id", 456));
    Assertions.assertEquals(456, record.getInt("ID"));
    Assertions.assertEquals(1, record.size());
    record.set("ID", null);
    Assertions.assertTrue(record.containsKey("id"));
    Assertions.assertNull(record.get("id"));
  }

  @Test
  public void test_getReq() {
    var record = new DataRecord().set("ID", 123).set("NULL_VALUE", null);
    Assertions.assertEquals(Integer.valueOf(123), record.getReq("id"));
    assertFailedGet("getReq", "NULL_VALUE", null, () -> record.getReq("NULL_VALUE"));
    assertFailedGet("getReq", "missing", null, () -> record.getReq("missing"));
  }

  @Test
  public void test_getBool() {
    var expected = true;
    var fallback = false;
    var record = new DataRecord().set("VALUE", expected).set("nullValue", null).set("wrong", "true");
    Assertions.assertEquals(expected, record.getBool("value"));
    Assertions.assertEquals(expected, record.getBool("value", fallback));
    Assertions.assertEquals(Boolean.valueOf(expected), record.getBoolOpt("value"));
    Assertions.assertEquals(Boolean.valueOf(expected), record.getBoolOpt("value", fallback));

    for (var key : new String[] { "nullValue", "missing", "wrong" }) {
      var cause = key.equals("wrong") ? ClassCastException.class : null;
      assertFailedGet("getBool", key, cause, () -> record.getBool(key));
      Assertions.assertEquals(fallback, record.getBool(key, fallback));
      Assertions.assertEquals(Boolean.valueOf(fallback), record.getBoolOpt(key, fallback));
      Assertions.assertNull(record.getBoolOpt(key, null));
      if (cause == null) {
        Assertions.assertNull(record.getBoolOpt(key));
      } else {
        assertFailedGet("getBoolOpt", key, cause, () -> record.getBoolOpt(key));
      }
    }
  }

  @Test
  public void test_getByte() {
    var expected = (byte) 12;
    var fallback = (byte) 7;
    var record = new DataRecord().set("VALUE", expected).set("nullValue", null).set("wrong", 12);
    Assertions.assertEquals(expected, record.getByte("value"));
    Assertions.assertEquals(expected, record.getByte("value", fallback));
    Assertions.assertEquals(Byte.valueOf(expected), record.getByteOpt("value"));
    Assertions.assertEquals(Byte.valueOf(expected), record.getByteOpt("value", fallback));

    for (var key : new String[] { "nullValue", "missing", "wrong" }) {
      var cause = key.equals("wrong") ? ClassCastException.class : null;
      assertFailedGet("getByte", key, cause, () -> record.getByte(key));
      Assertions.assertEquals(fallback, record.getByte(key, fallback));
      Assertions.assertEquals(Byte.valueOf(fallback), record.getByteOpt(key, fallback));
      Assertions.assertNull(record.getByteOpt(key, null));
      if (cause == null) {
        Assertions.assertNull(record.getByteOpt(key));
      } else {
        assertFailedGet("getByteOpt", key, cause, () -> record.getByteOpt(key));
      }
    }
  }

  @Test
  public void test_getShort() {
    var expected = (short) 12;
    var fallback = (short) 7;
    var record = new DataRecord().set("VALUE", expected).set("nullValue", null).set("wrong", 12);
    Assertions.assertEquals(expected, record.getShort("value"));
    Assertions.assertEquals(expected, record.getShort("value", fallback));
    Assertions.assertEquals(Short.valueOf(expected), record.getShortOpt("value"));
    Assertions.assertEquals(Short.valueOf(expected), record.getShortOpt("value", fallback));

    for (var key : new String[] { "nullValue", "missing", "wrong" }) {
      var cause = key.equals("wrong") ? ClassCastException.class : null;
      assertFailedGet("getShort", key, cause, () -> record.getShort(key));
      Assertions.assertEquals(fallback, record.getShort(key, fallback));
      Assertions.assertEquals(Short.valueOf(fallback), record.getShortOpt(key, fallback));
      Assertions.assertNull(record.getShortOpt(key, null));
      if (cause == null) {
        Assertions.assertNull(record.getShortOpt(key));
      } else {
        assertFailedGet("getShortOpt", key, cause, () -> record.getShortOpt(key));
      }
    }
  }

  @Test
  public void test_getInt() {
    var expected = 123;
    var fallback = 7;
    var record = new DataRecord().set("VALUE", expected).set("nullValue", null).set("wrong", 123L);
    Assertions.assertEquals(expected, record.getInt("value"));
    Assertions.assertEquals(expected, record.getInt("value", fallback));
    Assertions.assertEquals(Integer.valueOf(expected), record.getIntOpt("value"));
    Assertions.assertEquals(Integer.valueOf(expected), record.getIntOpt("value", fallback));

    for (var key : new String[] { "nullValue", "missing", "wrong" }) {
      var cause = key.equals("wrong") ? ClassCastException.class : null;
      assertFailedGet("getInt", key, cause, () -> record.getInt(key));
      Assertions.assertEquals(fallback, record.getInt(key, fallback));
      Assertions.assertEquals(Integer.valueOf(fallback), record.getIntOpt(key, fallback));
      Assertions.assertNull(record.getIntOpt(key, null));
      if (cause == null) {
        Assertions.assertNull(record.getIntOpt(key));
      } else {
        assertFailedGet("getIntOpt", key, cause, () -> record.getIntOpt(key));
      }
    }
  }

  @Test
  public void test_getLong() {
    var expected = 123L;
    var fallback = 7L;
    var record = new DataRecord().set("VALUE", expected).set("nullValue", null).set("wrong", 123);
    Assertions.assertEquals(expected, record.getLong("value"));
    Assertions.assertEquals(expected, record.getLong("value", fallback));
    Assertions.assertEquals(Long.valueOf(expected), record.getLongOpt("value"));
    Assertions.assertEquals(Long.valueOf(expected), record.getLongOpt("value", fallback));

    for (var key : new String[] { "nullValue", "missing", "wrong" }) {
      var cause = key.equals("wrong") ? ClassCastException.class : null;
      assertFailedGet("getLong", key, cause, () -> record.getLong(key));
      Assertions.assertEquals(fallback, record.getLong(key, fallback));
      Assertions.assertEquals(Long.valueOf(fallback), record.getLongOpt(key, fallback));
      Assertions.assertNull(record.getLongOpt(key, null));
      if (cause == null) {
        Assertions.assertNull(record.getLongOpt(key));
      } else {
        assertFailedGet("getLongOpt", key, cause, () -> record.getLongOpt(key));
      }
    }
  }

  @Test
  public void test_getFloat() {
    var expected = 12.5f;
    var fallback = 7.0f;
    var record = new DataRecord().set("VALUE", expected).set("nullValue", null).set("wrong", 12.5d);
    Assertions.assertEquals(expected, record.getFloat("value"));
    Assertions.assertEquals(expected, record.getFloat("value", fallback));
    Assertions.assertEquals(Float.valueOf(expected), record.getFloatOpt("value"));
    Assertions.assertEquals(Float.valueOf(expected), record.getFloatOpt("value", fallback));

    for (var key : new String[] { "nullValue", "missing", "wrong" }) {
      var cause = key.equals("wrong") ? ClassCastException.class : null;
      assertFailedGet("getFloat", key, cause, () -> record.getFloat(key));
      Assertions.assertEquals(fallback, record.getFloat(key, fallback));
      Assertions.assertEquals(Float.valueOf(fallback), record.getFloatOpt(key, fallback));
      Assertions.assertNull(record.getFloatOpt(key, null));
      if (cause == null) {
        Assertions.assertNull(record.getFloatOpt(key));
      } else {
        assertFailedGet("getFloatOpt", key, cause, () -> record.getFloatOpt(key));
      }
    }
  }

  @Test
  public void test_getDouble() {
    var expected = 12.5d;
    var fallback = 7.0d;
    var record = new DataRecord().set("VALUE", expected).set("nullValue", null).set("wrong", 12.5f);
    Assertions.assertEquals(expected, record.getDouble("value"));
    Assertions.assertEquals(expected, record.getDouble("value", fallback));
    Assertions.assertEquals(Double.valueOf(expected), record.getDoubleOpt("value"));
    Assertions.assertEquals(Double.valueOf(expected), record.getDoubleOpt("value", fallback));

    for (var key : new String[] { "nullValue", "missing", "wrong" }) {
      var cause = key.equals("wrong") ? ClassCastException.class : null;
      assertFailedGet("getDouble", key, cause, () -> record.getDouble(key));
      Assertions.assertEquals(fallback, record.getDouble(key, fallback));
      Assertions.assertEquals(Double.valueOf(fallback), record.getDoubleOpt(key, fallback));
      Assertions.assertNull(record.getDoubleOpt(key, null));
      if (cause == null) {
        Assertions.assertNull(record.getDoubleOpt(key));
      } else {
        assertFailedGet("getDoubleOpt", key, cause, () -> record.getDoubleOpt(key));
      }
    }
  }

  @Test
  public void test_getString() {
    var expected = " abc ";
    var fallback = "fallback";
    var record = new DataRecord().set("VALUE", expected).set("nullValue", null).set("wrong", 123);
    Assertions.assertEquals(expected, record.getStringReq("value"));
    Assertions.assertEquals(expected, record.getString("value"));
    Assertions.assertEquals(expected, record.getString("value", fallback));

    for (var key : new String[] { "nullValue", "missing", "wrong" }) {
      var cause = key.equals("wrong") ? ClassCastException.class : null;
      assertFailedGet("getStringReq", key, cause, () -> record.getStringReq(key));
      Assertions.assertEquals(fallback, record.getString(key, fallback));
      Assertions.assertNull(record.getString(key, null));
      if (cause == null) {
        Assertions.assertNull(record.getString(key));
      } else {
        assertFailedGet("getString", key, cause, () -> record.getString(key));
      }
    }
  }

  @Test
  public void test_getDecimal() {
    var expected = new BigDecimal("12.50");
    var fallback = BigDecimal.ZERO;
    var record = new DataRecord().set("VALUE", expected).set("nullValue", null).set("wrong", 12.5d);
    Assertions.assertEquals(expected, record.getDecimalReq("value"));
    Assertions.assertEquals(expected, record.getDecimal("value"));
    Assertions.assertEquals(expected, record.getDecimal("value", fallback));

    for (var key : new String[] { "nullValue", "missing", "wrong" }) {
      var cause = key.equals("wrong") ? ClassCastException.class : null;
      assertFailedGet("getDecimalReq", key, cause, () -> record.getDecimalReq(key));
      Assertions.assertEquals(fallback, record.getDecimal(key, fallback));
      Assertions.assertNull(record.getDecimal(key, null));
      if (cause == null) {
        Assertions.assertNull(record.getDecimal(key));
      } else {
        assertFailedGet("getDecimal", key, cause, () -> record.getDecimal(key));
      }
    }
  }

  @Test
  public void test_getUUID() {
    var expected = UUID.fromString("12345678-1234-1234-1234-123456789abc");
    var fallback = new UUID(0, 0);
    var record = new DataRecord().set("VALUE", expected).set("nullValue", null).set("wrong", expected.toString());
    Assertions.assertEquals(expected, record.getUUIDReq("value"));
    Assertions.assertEquals(expected, record.getUUID("value"));
    Assertions.assertEquals(expected, record.getUUID("value", fallback));

    for (var key : new String[] { "nullValue", "missing", "wrong" }) {
      var cause = key.equals("wrong") ? ClassCastException.class : null;
      assertFailedGet("getUUIDReq", key, cause, () -> record.getUUIDReq(key));
      Assertions.assertEquals(fallback, record.getUUID(key, fallback));
      Assertions.assertNull(record.getUUID(key, null));
      if (cause == null) {
        Assertions.assertNull(record.getUUID(key));
      } else {
        assertFailedGet("getUUID", key, cause, () -> record.getUUID(key));
      }
    }
  }

  @Test
  public void test_getBytes() {
    var expected = new byte[] { 1, 2, 3 };
    var fallback = new byte[] { 0 };
    var record = new DataRecord().set("VALUE", expected).set("nullValue", null).set("wrong", "abc");
    Assertions.assertSame(expected, record.getBytesReq("value"));
    Assertions.assertSame(expected, record.getBytes("value"));
    Assertions.assertSame(expected, record.getBytes("value", fallback));

    for (var key : new String[] { "nullValue", "missing", "wrong" }) {
      var cause = key.equals("wrong") ? ClassCastException.class : null;
      assertFailedGet("getBytesReq", key, cause, () -> record.getBytesReq(key));
      Assertions.assertSame(fallback, record.getBytes(key, fallback));
      Assertions.assertNull(record.getBytes(key, null));
      if (cause == null) {
        Assertions.assertNull(record.getBytes(key));
      } else {
        assertFailedGet("getBytes", key, cause, () -> record.getBytes(key));
      }
    }
  }

  @Test
  public void test_getLocalDate() {
    var expected = LocalDate.of(2026, 1, 2);
    var fallback = LocalDate.of(2000, 1, 1);
    var record = new DataRecord().set("VALUE", expected).set("nullValue", null).set("wrong",
        java.sql.Date.valueOf(expected));
    Assertions.assertEquals(expected, record.getLocalDateReq("value"));
    Assertions.assertEquals(expected, record.getLocalDate("value"));
    Assertions.assertEquals(expected, record.getLocalDate("value", fallback));

    for (var key : new String[] { "nullValue", "missing", "wrong" }) {
      var cause = key.equals("wrong") ? ClassCastException.class : null;
      assertFailedGet("getLocalDateReq", key, cause, () -> record.getLocalDateReq(key));
      Assertions.assertEquals(fallback, record.getLocalDate(key, fallback));
      Assertions.assertNull(record.getLocalDate(key, null));
      if (cause == null) {
        Assertions.assertNull(record.getLocalDate(key));
      } else {
        assertFailedGet("getLocalDate", key, cause, () -> record.getLocalDate(key));
      }
    }
  }

  @Test
  public void test_getLocalTime() {
    var expected = LocalTime.of(12, 30);
    var fallback = LocalTime.MIDNIGHT;
    var record = new DataRecord().set("VALUE", expected).set("nullValue", null).set("wrong",
        java.sql.Time.valueOf(expected));
    Assertions.assertEquals(expected, record.getLocalTimeReq("value"));
    Assertions.assertEquals(expected, record.getLocalTime("value"));
    Assertions.assertEquals(expected, record.getLocalTime("value", fallback));

    for (var key : new String[] { "nullValue", "missing", "wrong" }) {
      var cause = key.equals("wrong") ? ClassCastException.class : null;
      assertFailedGet("getLocalTimeReq", key, cause, () -> record.getLocalTimeReq(key));
      Assertions.assertEquals(fallback, record.getLocalTime(key, fallback));
      Assertions.assertNull(record.getLocalTime(key, null));
      if (cause == null) {
        Assertions.assertNull(record.getLocalTime(key));
      } else {
        assertFailedGet("getLocalTime", key, cause, () -> record.getLocalTime(key));
      }
    }
  }

  @Test
  public void test_getLocalDateTime() {
    var expected = LocalDateTime.of(2026, 1, 2, 12, 30);
    var fallback = LocalDateTime.of(2000, 1, 1, 0, 0);
    var record = new DataRecord().set("VALUE", expected).set("nullValue", null).set("wrong",
        java.sql.Timestamp.valueOf(expected));
    Assertions.assertEquals(expected, record.getLocalDateTimeReq("value"));
    Assertions.assertEquals(expected, record.getLocalDateTime("value"));
    Assertions.assertEquals(expected, record.getLocalDateTime("value", fallback));

    for (var key : new String[] { "nullValue", "missing", "wrong" }) {
      var cause = key.equals("wrong") ? ClassCastException.class : null;
      assertFailedGet("getLocalDateTimeReq", key, cause, () -> record.getLocalDateTimeReq(key));
      Assertions.assertEquals(fallback, record.getLocalDateTime(key, fallback));
      Assertions.assertNull(record.getLocalDateTime(key, null));
      if (cause == null) {
        Assertions.assertNull(record.getLocalDateTime(key));
      } else {
        assertFailedGet("getLocalDateTime", key, cause, () -> record.getLocalDateTime(key));
      }
    }
  }

  @Test
  public void test_getYearMonth() {
    var expected = YearMonth.of(2026, 1);
    var fallback = YearMonth.of(2000, 1);
    var record = new DataRecord().set("VALUE", expected).set("nullValue", null).set("wrong", expected.toString());
    Assertions.assertEquals(expected, record.getYearMonthReq("value"));
    Assertions.assertEquals(expected, record.getYearMonth("value"));
    Assertions.assertEquals(expected, record.getYearMonth("value", fallback));

    for (var key : new String[] { "nullValue", "missing", "wrong" }) {
      var cause = key.equals("wrong") ? ClassCastException.class : null;
      assertFailedGet("getYearMonthReq", key, cause, () -> record.getYearMonthReq(key));
      Assertions.assertEquals(fallback, record.getYearMonth(key, fallback));
      Assertions.assertNull(record.getYearMonth(key, null));
      if (cause == null) {
        Assertions.assertNull(record.getYearMonth(key));
      } else {
        assertFailedGet("getYearMonth", key, cause, () -> record.getYearMonth(key));
      }
    }
  }

  @Test
  public void test_getOffsetTime() {
    var expected = OffsetTime.parse("12:30:00+02:00");
    var fallback = OffsetTime.parse("00:00:00Z");
    var record = new DataRecord().set("VALUE", expected).set("nullValue", null).set("wrong", expected.toString());
    Assertions.assertEquals(expected, record.getOffsetTimeReq("value"));
    Assertions.assertEquals(expected, record.getOffsetTime("value"));
    Assertions.assertEquals(expected, record.getOffsetTime("value", fallback));

    for (var key : new String[] { "nullValue", "missing", "wrong" }) {
      var cause = key.equals("wrong") ? ClassCastException.class : null;
      assertFailedGet("getOffsetTimeReq", key, cause, () -> record.getOffsetTimeReq(key));
      Assertions.assertEquals(fallback, record.getOffsetTime(key, fallback));
      Assertions.assertNull(record.getOffsetTime(key, null));
      if (cause == null) {
        Assertions.assertNull(record.getOffsetTime(key));
      } else {
        assertFailedGet("getOffsetTime", key, cause, () -> record.getOffsetTime(key));
      }
    }
  }

  @Test
  public void test_getOffsetDateTime() {
    var expected = OffsetDateTime.parse("2026-01-02T12:30:00+02:00");
    var fallback = OffsetDateTime.parse("2000-01-01T00:00:00Z");
    var record = new DataRecord().set("VALUE", expected).set("nullValue", null).set("wrong", expected.toString());
    Assertions.assertEquals(expected, record.getOffsetDateTimeReq("value"));
    Assertions.assertEquals(expected, record.getOffsetDateTime("value"));
    Assertions.assertEquals(expected, record.getOffsetDateTime("value", fallback));

    for (var key : new String[] { "nullValue", "missing", "wrong" }) {
      var cause = key.equals("wrong") ? ClassCastException.class : null;
      assertFailedGet("getOffsetDateTimeReq", key, cause, () -> record.getOffsetDateTimeReq(key));
      Assertions.assertEquals(fallback, record.getOffsetDateTime(key, fallback));
      Assertions.assertNull(record.getOffsetDateTime(key, null));
      if (cause == null) {
        Assertions.assertNull(record.getOffsetDateTime(key));
      } else {
        assertFailedGet("getOffsetDateTime", key, cause, () -> record.getOffsetDateTime(key));
      }
    }
  }

  @Test
  public void test_getInstant() {
    var expected = Instant.parse("2026-01-02T12:30:00Z");
    var fallback = Instant.EPOCH;
    var record = new DataRecord().set("VALUE", expected).set("nullValue", null).set("wrong",
        java.util.Date.from(expected));
    Assertions.assertEquals(expected, record.getInstantReq("value"));
    Assertions.assertEquals(expected, record.getInstant("value"));
    Assertions.assertEquals(expected, record.getInstant("value", fallback));

    for (var key : new String[] { "nullValue", "missing", "wrong" }) {
      var cause = key.equals("wrong") ? ClassCastException.class : null;
      assertFailedGet("getInstantReq", key, cause, () -> record.getInstantReq(key));
      Assertions.assertEquals(fallback, record.getInstant(key, fallback));
      Assertions.assertNull(record.getInstant(key, null));
      if (cause == null) {
        Assertions.assertNull(record.getInstant(key));
      } else {
        assertFailedGet("getInstant", key, cause, () -> record.getInstant(key));
      }
    }
  }

  @Test
  public void test_getDuration() {
    var expected = Duration.ofMinutes(30);
    var fallback = Duration.ZERO;
    var record = new DataRecord().set("VALUE", expected).set("nullValue", null).set("wrong", expected.toString());
    Assertions.assertEquals(expected, record.getDurationReq("value"));
    Assertions.assertEquals(expected, record.getDuration("value"));
    Assertions.assertEquals(expected, record.getDuration("value", fallback));

    for (var key : new String[] { "nullValue", "missing", "wrong" }) {
      var cause = key.equals("wrong") ? ClassCastException.class : null;
      assertFailedGet("getDurationReq", key, cause, () -> record.getDurationReq(key));
      Assertions.assertEquals(fallback, record.getDuration(key, fallback));
      Assertions.assertNull(record.getDuration(key, null));
      if (cause == null) {
        Assertions.assertNull(record.getDuration(key));
      } else {
        assertFailedGet("getDuration", key, cause, () -> record.getDuration(key));
      }
    }
  }

  @Test
  public void test_getEnum() {
    var expected = Status.ACTIVE;
    var fallback = Status.INACTIVE;
    var record = new DataRecord().set("VALUE", expected).set("nullValue", null).set("wrong", "ACTIVE");
    Assertions.assertEquals(expected, record.getEnumReq("value", Status.class));
    Assertions.assertEquals(expected, record.getEnum("value", Status.class));
    Assertions.assertEquals(expected, record.getEnum("value", Status.class, fallback));

    for (var key : new String[] { "nullValue", "missing", "wrong" }) {
      var cause = key.equals("wrong") ? ClassCastException.class : null;
      assertFailedGet("getEnumReq", key, cause, () -> record.getEnumReq(key, Status.class));
      Assertions.assertEquals(fallback, record.getEnum(key, Status.class, fallback));
      Assertions.assertNull(record.getEnum(key, Status.class, null));
      if (cause == null) {
        Assertions.assertNull(record.getEnum(key, Status.class));
      } else {
        assertFailedGet("getEnum", key, cause, () -> record.getEnum(key, Status.class));
      }
    }
  }

  @Test
  public void test_getFloat_non_finite() {
    for (var expected : new float[] { Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY }) {
      var record = new DataRecord().set("value", expected);
      Assertions.assertEquals(expected, record.getFloat("value"));
      Assertions.assertEquals(expected, record.getFloat("value", 7.0f));
      Assertions.assertEquals(Float.valueOf(expected), record.getFloatOpt("value"));
      Assertions.assertEquals(Float.valueOf(expected), record.getFloatOpt("value", null));
    }
  }

  @Test
  public void test_getDouble_non_finite() {
    for (var expected : new double[] { Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY }) {
      var record = new DataRecord().set("value", expected);
      Assertions.assertEquals(expected, record.getDouble("value"));
      Assertions.assertEquals(expected, record.getDouble("value", 7.0d));
      Assertions.assertEquals(Double.valueOf(expected), record.getDoubleOpt("value"));
      Assertions.assertEquals(Double.valueOf(expected), record.getDoubleOpt("value", null));
    }
  }

  @Test
  public void test_toValues() {
    var record = new DataRecord().set("ID", 123).set("NAME", "Alice").set("NOTE", null);
    Assertions.assertArrayEquals(new Object[] { "Alice", 123, null, null, 123 },
        record.toValues(new String[] { "name", "id", "note", "missing", "ID" }));
    Assertions.assertArrayEquals(new Object[0], record.toValues(new String[0]));
  }

  private static void assertFailedGet(String method, String columnLabel, Class<? extends Throwable> cause,
      Executable executable) {
    var ex = Assertions.assertThrows(IllegalStateException.class, executable);
    Assertions.assertEquals("Failed to " + method + "('" + columnLabel + "')", ex.getMessage());
    if (cause == null) {
      Assertions.assertNull(ex.getCause());
    } else {
      Assertions.assertInstanceOf(cause, ex.getCause());
    }
  }
}
