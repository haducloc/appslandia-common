// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.csv;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.OffsetTime;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.UUID;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.appslandia.common.base.BoolFormatException;

/**
 *
 * @author Loc Ha
 *
 */
public class CsvRecordTest {

  private enum Status {
    ACTIVE, INACTIVE
  }

  @Test
  public void test_length() {
    var record = new CsvRecord(new String[] { "a", null, "" });
    Assertions.assertEquals(3, record.length());
    Assertions.assertEquals(0, new CsvRecord(new String[0]).length());
  }

  @Test
  public void test_getString() {
    var record = new CsvRecord(new String[] { " abc ", null, "" });
    Assertions.assertEquals(" abc ", record.getString(0));
    Assertions.assertEquals(" abc ", record.getStringReq(0));
    Assertions.assertNull(record.getString(1));
    Assertions.assertEquals("fallback", record.getString(1, "fallback"));
    Assertions.assertEquals(" abc ", record.getString(0, "fallback"));
    Assertions.assertEquals("", record.getStringReq(2));
    Assertions.assertEquals("", record.getString(2, "fallback"));
    assertFailedGet("getStringReq", 1, null, () -> record.getStringReq(1));
  }

  @Test
  public void test_index_invalid() {
    var record = new CsvRecord(new String[] { "1" });
    Assertions.assertThrows(IndexOutOfBoundsException.class, () -> record.getString(-1));
    Assertions.assertThrows(IndexOutOfBoundsException.class, () -> record.getInt(1, 9));
    Assertions.assertThrows(IndexOutOfBoundsException.class, () -> record.set(1, "x"));
  }

  @Test
  public void test_applyProcessor() {
    var record = new CsvRecord(new String[] { " a ", " b ", null });
    record.applyProcessor(v -> v == null ? "empty" : v.strip(), 0, 2);
    Assertions.assertEquals("a", record.getString(0));
    Assertions.assertEquals(" b ", record.getString(1));
    Assertions.assertEquals("empty", record.getString(2));
  }

  @Test
  public void test_applyProcessor_invalid_index() {
    var record = new CsvRecord(new String[] { "a", "b" });
    Assertions.assertThrows(IndexOutOfBoundsException.class, () -> record.applyProcessor(v -> "changed", 0, 2));
    Assertions.assertEquals("a", record.getString(0));
  }

  @Test
  public void test_getIntZeroPadded() {
    var record = new CsvRecord(new String[] { "12", null, "invalid" });
    Assertions.assertEquals("0012", record.getIntZeroPadded(0, 4));
    Assertions.assertNull(record.getIntZeroPadded(1, 4));
    assertFailedGet("getIntZeroPadded", 2, NumberFormatException.class, () -> record.getIntZeroPadded(2, 4));
  }

  @Test
  public void test_getBool() {
    var record = new CsvRecord(new String[] { "true", null, "invalid" });
    Assertions.assertEquals(true, record.getBool(0));
    Assertions.assertEquals(true, record.getBool(0, false));
    Assertions.assertEquals(Boolean.valueOf(true), record.getBoolOpt(0));
    Assertions.assertEquals(Boolean.valueOf(true), record.getBoolOpt(0, false));
    assertFailedGet("getBool", 1, null, () -> record.getBool(1));
    assertFailedGet("getBool", 2, BoolFormatException.class, () -> record.getBool(2));
    Assertions.assertNull(record.getBoolOpt(1));
    assertFailedGet("getBoolOpt", 2, BoolFormatException.class, () -> record.getBoolOpt(2));
    Assertions.assertEquals(false, record.getBool(1, false));
    Assertions.assertEquals(Boolean.valueOf(false), record.getBoolOpt(1, false));
    Assertions.assertNull(record.getBoolOpt(1, null));
    Assertions.assertEquals(false, record.getBool(2, false));
    Assertions.assertEquals(Boolean.valueOf(false), record.getBoolOpt(2, false));
    Assertions.assertNull(record.getBoolOpt(2, null));
  }

  @Test
  public void test_getByte() {
    var record = new CsvRecord(new String[] { "127", null, "invalid" });
    Assertions.assertEquals((byte) 127, record.getByte(0));
    Assertions.assertEquals((byte) 127, record.getByte(0, (byte) 7));
    Assertions.assertEquals(Byte.valueOf((byte) 127), record.getByteOpt(0));
    Assertions.assertEquals(Byte.valueOf((byte) 127), record.getByteOpt(0, (byte) 7));
    assertFailedGet("getByte", 1, null, () -> record.getByte(1));
    assertFailedGet("getByte", 2, NumberFormatException.class, () -> record.getByte(2));
    Assertions.assertNull(record.getByteOpt(1));
    assertFailedGet("getByteOpt", 2, NumberFormatException.class, () -> record.getByteOpt(2));
    Assertions.assertEquals((byte) 7, record.getByte(1, (byte) 7));
    Assertions.assertEquals(Byte.valueOf((byte) 7), record.getByteOpt(1, (byte) 7));
    Assertions.assertNull(record.getByteOpt(1, null));
    Assertions.assertEquals((byte) 7, record.getByte(2, (byte) 7));
    Assertions.assertEquals(Byte.valueOf((byte) 7), record.getByteOpt(2, (byte) 7));
    Assertions.assertNull(record.getByteOpt(2, null));
  }

  @Test
  public void test_getShort() {
    var record = new CsvRecord(new String[] { "32767", null, "invalid" });
    Assertions.assertEquals((short) 32767, record.getShort(0));
    Assertions.assertEquals((short) 32767, record.getShort(0, (short) 7));
    Assertions.assertEquals(Short.valueOf((short) 32767), record.getShortOpt(0));
    Assertions.assertEquals(Short.valueOf((short) 32767), record.getShortOpt(0, (short) 7));
    assertFailedGet("getShort", 1, null, () -> record.getShort(1));
    assertFailedGet("getShort", 2, NumberFormatException.class, () -> record.getShort(2));
    Assertions.assertNull(record.getShortOpt(1));
    assertFailedGet("getShortOpt", 2, NumberFormatException.class, () -> record.getShortOpt(2));
    Assertions.assertEquals((short) 7, record.getShort(1, (short) 7));
    Assertions.assertEquals(Short.valueOf((short) 7), record.getShortOpt(1, (short) 7));
    Assertions.assertNull(record.getShortOpt(1, null));
    Assertions.assertEquals((short) 7, record.getShort(2, (short) 7));
    Assertions.assertEquals(Short.valueOf((short) 7), record.getShortOpt(2, (short) 7));
    Assertions.assertNull(record.getShortOpt(2, null));
  }

  @Test
  public void test_getInt() {
    var record = new CsvRecord(new String[] { "2147483647", null, "invalid" });
    Assertions.assertEquals(2147483647, record.getInt(0));
    Assertions.assertEquals(2147483647, record.getInt(0, 7));
    Assertions.assertEquals(Integer.valueOf(2147483647), record.getIntOpt(0));
    Assertions.assertEquals(Integer.valueOf(2147483647), record.getIntOpt(0, 7));
    assertFailedGet("getInt", 1, null, () -> record.getInt(1));
    assertFailedGet("getInt", 2, NumberFormatException.class, () -> record.getInt(2));
    Assertions.assertNull(record.getIntOpt(1));
    assertFailedGet("getIntOpt", 2, NumberFormatException.class, () -> record.getIntOpt(2));
    Assertions.assertEquals(7, record.getInt(1, 7));
    Assertions.assertEquals(Integer.valueOf(7), record.getIntOpt(1, 7));
    Assertions.assertNull(record.getIntOpt(1, null));
    Assertions.assertEquals(7, record.getInt(2, 7));
    Assertions.assertEquals(Integer.valueOf(7), record.getIntOpt(2, 7));
    Assertions.assertNull(record.getIntOpt(2, null));
  }

  @Test
  public void test_getLong() {
    var record = new CsvRecord(new String[] { "9223372036854775807", null, "invalid" });
    Assertions.assertEquals(Long.MAX_VALUE, record.getLong(0));
    Assertions.assertEquals(Long.MAX_VALUE, record.getLong(0, 7L));
    Assertions.assertEquals(Long.valueOf(Long.MAX_VALUE), record.getLongOpt(0));
    Assertions.assertEquals(Long.valueOf(Long.MAX_VALUE), record.getLongOpt(0, 7L));
    assertFailedGet("getLong", 1, null, () -> record.getLong(1));
    assertFailedGet("getLong", 2, NumberFormatException.class, () -> record.getLong(2));
    Assertions.assertNull(record.getLongOpt(1));
    assertFailedGet("getLongOpt", 2, NumberFormatException.class, () -> record.getLongOpt(2));
    Assertions.assertEquals(7L, record.getLong(1, 7L));
    Assertions.assertEquals(Long.valueOf(7L), record.getLongOpt(1, 7L));
    Assertions.assertNull(record.getLongOpt(1, null));
    Assertions.assertEquals(7L, record.getLong(2, 7L));
    Assertions.assertEquals(Long.valueOf(7L), record.getLongOpt(2, 7L));
    Assertions.assertNull(record.getLongOpt(2, null));
  }

  @Test
  public void test_getFloat() {
    var record = new CsvRecord(new String[] { "12.5", null, "invalid" });
    Assertions.assertEquals(12.5f, record.getFloat(0));
    Assertions.assertEquals(12.5f, record.getFloat(0, 7.0f));
    Assertions.assertEquals(Float.valueOf(12.5f), record.getFloatOpt(0));
    Assertions.assertEquals(Float.valueOf(12.5f), record.getFloatOpt(0, 7.0f));
    assertFailedGet("getFloat", 1, null, () -> record.getFloat(1));
    assertFailedGet("getFloat", 2, NumberFormatException.class, () -> record.getFloat(2));
    Assertions.assertNull(record.getFloatOpt(1));
    assertFailedGet("getFloatOpt", 2, NumberFormatException.class, () -> record.getFloatOpt(2));
    Assertions.assertEquals(7.0f, record.getFloat(1, 7.0f));
    Assertions.assertEquals(Float.valueOf(7.0f), record.getFloatOpt(1, 7.0f));
    Assertions.assertNull(record.getFloatOpt(1, null));
    Assertions.assertEquals(7.0f, record.getFloat(2, 7.0f));
    Assertions.assertEquals(Float.valueOf(7.0f), record.getFloatOpt(2, 7.0f));
    Assertions.assertNull(record.getFloatOpt(2, null));
  }

  @Test
  public void test_getDouble() {
    var record = new CsvRecord(new String[] { "12.5", null, "invalid" });
    Assertions.assertEquals(12.5d, record.getDouble(0));
    Assertions.assertEquals(12.5d, record.getDouble(0, 7.0d));
    Assertions.assertEquals(Double.valueOf(12.5d), record.getDoubleOpt(0));
    Assertions.assertEquals(Double.valueOf(12.5d), record.getDoubleOpt(0, 7.0d));
    assertFailedGet("getDouble", 1, null, () -> record.getDouble(1));
    assertFailedGet("getDouble", 2, NumberFormatException.class, () -> record.getDouble(2));
    Assertions.assertNull(record.getDoubleOpt(1));
    assertFailedGet("getDoubleOpt", 2, NumberFormatException.class, () -> record.getDoubleOpt(2));
    Assertions.assertEquals(7.0d, record.getDouble(1, 7.0d));
    Assertions.assertEquals(Double.valueOf(7.0d), record.getDoubleOpt(1, 7.0d));
    Assertions.assertNull(record.getDoubleOpt(1, null));
    Assertions.assertEquals(7.0d, record.getDouble(2, 7.0d));
    Assertions.assertEquals(Double.valueOf(7.0d), record.getDoubleOpt(2, 7.0d));
    Assertions.assertNull(record.getDoubleOpt(2, null));
  }

  @Test
  public void test_getByte_invalid_range() {
    for (var value : new String[] { "128", "-129" }) {
      var record = new CsvRecord(new String[] { value });
      assertFailedGet("getByte", 0, NumberFormatException.class, () -> record.getByte(0));
      assertFailedGet("getByteOpt", 0, NumberFormatException.class, () -> record.getByteOpt(0));
      Assertions.assertEquals((byte) 7, record.getByte(0, (byte) 7));
      Assertions.assertNull(record.getByteOpt(0, null));
    }
  }

  @Test
  public void test_getShort_invalid_range() {
    for (var value : new String[] { "32768", "-32769" }) {
      var record = new CsvRecord(new String[] { value });
      assertFailedGet("getShort", 0, NumberFormatException.class, () -> record.getShort(0));
      assertFailedGet("getShortOpt", 0, NumberFormatException.class, () -> record.getShortOpt(0));
      Assertions.assertEquals((short) 7, record.getShort(0, (short) 7));
      Assertions.assertNull(record.getShortOpt(0, null));
    }
  }

  @Test
  public void test_getInt_invalid_range() {
    for (var value : new String[] { "2147483648", "-2147483649" }) {
      var record = new CsvRecord(new String[] { value });
      assertFailedGet("getInt", 0, NumberFormatException.class, () -> record.getInt(0));
      assertFailedGet("getIntOpt", 0, NumberFormatException.class, () -> record.getIntOpt(0));
      Assertions.assertEquals(7, record.getInt(0, 7));
      Assertions.assertNull(record.getIntOpt(0, null));
    }
  }

  @Test
  public void test_getLong_invalid_range() {
    for (var value : new String[] { "9223372036854775808", "-9223372036854775809" }) {
      var record = new CsvRecord(new String[] { value });
      assertFailedGet("getLong", 0, NumberFormatException.class, () -> record.getLong(0));
      assertFailedGet("getLongOpt", 0, NumberFormatException.class, () -> record.getLongOpt(0));
      Assertions.assertEquals(7L, record.getLong(0, 7L));
      Assertions.assertNull(record.getLongOpt(0, null));
    }
  }

  @Test
  public void test_getFloat_non_finite() {
    var record = new CsvRecord(new String[] { "NaN", "Infinity", "-Infinity", "1e1000" });

    Assertions.assertTrue(Float.isNaN(record.getFloat(0)));
    Assertions.assertEquals(Float.POSITIVE_INFINITY, record.getFloat(1));
    Assertions.assertEquals(Float.NEGATIVE_INFINITY, record.getFloat(2));
    Assertions.assertEquals(Float.POSITIVE_INFINITY, record.getFloat(3));

    for (int i = 0; i < record.length(); i++) {
      var expected = record.getFloat(i);
      Assertions.assertEquals(Float.valueOf(expected), record.getFloatOpt(i));
      Assertions.assertEquals(expected, record.getFloat(i, 7.0f));
      Assertions.assertEquals(Float.valueOf(expected), record.getFloatOpt(i, null));
    }
  }

  @Test
  public void test_getDouble_non_finite() {
    var record = new CsvRecord(new String[] { "NaN", "Infinity", "-Infinity", "1e1000" });

    Assertions.assertTrue(Double.isNaN(record.getDouble(0)));
    Assertions.assertEquals(Double.POSITIVE_INFINITY, record.getDouble(1));
    Assertions.assertEquals(Double.NEGATIVE_INFINITY, record.getDouble(2));
    Assertions.assertEquals(Double.POSITIVE_INFINITY, record.getDouble(3));

    for (int i = 0; i < record.length(); i++) {
      var expected = record.getDouble(i);
      Assertions.assertEquals(Double.valueOf(expected), record.getDoubleOpt(i));
      Assertions.assertEquals(expected, record.getDouble(i, 7.0d));
      Assertions.assertEquals(Double.valueOf(expected), record.getDoubleOpt(i, null));
    }
  }

  @Test
  public void test_getDecimal() {
    var record = new CsvRecord(new String[] { "12.50", null, "invalid" });
    var expected = new BigDecimal("12.50");
    var fallback = BigDecimal.ZERO;
    Assertions.assertEquals(expected, record.getDecimalReq(0));
    Assertions.assertEquals(expected, record.getDecimal(0));
    Assertions.assertEquals(expected, record.getDecimal(0, fallback));
    assertFailedGet("getDecimalReq", 1, null, () -> record.getDecimalReq(1));
    Assertions.assertNull(record.getDecimal(1));
    assertFailedGet("getDecimalReq", 2, NumberFormatException.class, () -> record.getDecimalReq(2));
    assertFailedGet("getDecimal", 2, NumberFormatException.class, () -> record.getDecimal(2));
    Assertions.assertEquals(fallback, record.getDecimal(1, fallback));
    Assertions.assertNull(record.getDecimal(1, null));
    Assertions.assertEquals(fallback, record.getDecimal(2, fallback));
    Assertions.assertNull(record.getDecimal(2, null));
  }

  @Test
  public void test_getLocalDate() {
    var record = new CsvRecord(new String[] { "2024-02-29", null, "invalid" });
    var expected = LocalDate.of(2024, 2, 29);
    var fallback = LocalDate.of(2000, 1, 1);
    Assertions.assertEquals(expected, record.getLocalDateReq(0));
    Assertions.assertEquals(expected, record.getLocalDate(0));
    Assertions.assertEquals(expected, record.getLocalDate(0, fallback));
    assertFailedGet("getLocalDateReq", 1, null, () -> record.getLocalDateReq(1));
    Assertions.assertNull(record.getLocalDate(1));
    assertFailedGet("getLocalDateReq", 2, DateTimeParseException.class, () -> record.getLocalDateReq(2));
    assertFailedGet("getLocalDate", 2, DateTimeParseException.class, () -> record.getLocalDate(2));
    Assertions.assertEquals(fallback, record.getLocalDate(1, fallback));
    Assertions.assertNull(record.getLocalDate(1, null));
    Assertions.assertEquals(fallback, record.getLocalDate(2, fallback));
    Assertions.assertNull(record.getLocalDate(2, null));
  }

  @Test
  public void test_getLocalTime() {
    var record = new CsvRecord(new String[] { "12:34:56", null, "invalid" });
    var expected = LocalTime.of(12, 34, 56);
    var fallback = LocalTime.MIDNIGHT;
    Assertions.assertEquals(expected, record.getLocalTimeReq(0));
    Assertions.assertEquals(expected, record.getLocalTime(0));
    Assertions.assertEquals(expected, record.getLocalTime(0, fallback));
    assertFailedGet("getLocalTimeReq", 1, null, () -> record.getLocalTimeReq(1));
    Assertions.assertNull(record.getLocalTime(1));
    assertFailedGet("getLocalTimeReq", 2, DateTimeParseException.class, () -> record.getLocalTimeReq(2));
    assertFailedGet("getLocalTime", 2, DateTimeParseException.class, () -> record.getLocalTime(2));
    Assertions.assertEquals(fallback, record.getLocalTime(1, fallback));
    Assertions.assertNull(record.getLocalTime(1, null));
    Assertions.assertEquals(fallback, record.getLocalTime(2, fallback));
    Assertions.assertNull(record.getLocalTime(2, null));
  }

  @Test
  public void test_getLocalDateTime() {
    var record = new CsvRecord(new String[] { "2024-02-29T12:34:56", null, "invalid" });
    var expected = LocalDateTime.of(2024, 2, 29, 12, 34, 56);
    var fallback = LocalDateTime.of(2000, 1, 1, 0, 0);
    Assertions.assertEquals(expected, record.getLocalDateTimeReq(0));
    Assertions.assertEquals(expected, record.getLocalDateTime(0));
    Assertions.assertEquals(expected, record.getLocalDateTime(0, fallback));
    assertFailedGet("getLocalDateTimeReq", 1, null, () -> record.getLocalDateTimeReq(1));
    Assertions.assertNull(record.getLocalDateTime(1));
    assertFailedGet("getLocalDateTimeReq", 2, DateTimeParseException.class, () -> record.getLocalDateTimeReq(2));
    assertFailedGet("getLocalDateTime", 2, DateTimeParseException.class, () -> record.getLocalDateTime(2));
    Assertions.assertEquals(fallback, record.getLocalDateTime(1, fallback));
    Assertions.assertNull(record.getLocalDateTime(1, null));
    Assertions.assertEquals(fallback, record.getLocalDateTime(2, fallback));
    Assertions.assertNull(record.getLocalDateTime(2, null));
  }

  @Test
  public void test_getYearMonth() {
    var record = new CsvRecord(new String[] { "2024-02", null, "invalid" });
    var expected = YearMonth.of(2024, 2);
    var fallback = YearMonth.of(2000, 1);
    Assertions.assertEquals(expected, record.getYearMonthReq(0));
    Assertions.assertEquals(expected, record.getYearMonth(0));
    Assertions.assertEquals(expected, record.getYearMonth(0, fallback));
    assertFailedGet("getYearMonthReq", 1, null, () -> record.getYearMonthReq(1));
    Assertions.assertNull(record.getYearMonth(1));
    assertFailedGet("getYearMonthReq", 2, DateTimeParseException.class, () -> record.getYearMonthReq(2));
    assertFailedGet("getYearMonth", 2, DateTimeParseException.class, () -> record.getYearMonth(2));
    Assertions.assertEquals(fallback, record.getYearMonth(1, fallback));
    Assertions.assertNull(record.getYearMonth(1, null));
    Assertions.assertEquals(fallback, record.getYearMonth(2, fallback));
    Assertions.assertNull(record.getYearMonth(2, null));
  }

  @Test
  public void test_getOffsetTime() {
    var record = new CsvRecord(new String[] { "12:34:56+02:00", null, "invalid" });
    var expected = OffsetTime.parse("12:34:56+02:00");
    var fallback = OffsetTime.parse("00:00Z");
    Assertions.assertEquals(expected, record.getOffsetTimeReq(0));
    Assertions.assertEquals(expected, record.getOffsetTime(0));
    Assertions.assertEquals(expected, record.getOffsetTime(0, fallback));
    assertFailedGet("getOffsetTimeReq", 1, null, () -> record.getOffsetTimeReq(1));
    Assertions.assertNull(record.getOffsetTime(1));
    assertFailedGet("getOffsetTimeReq", 2, DateTimeParseException.class, () -> record.getOffsetTimeReq(2));
    assertFailedGet("getOffsetTime", 2, DateTimeParseException.class, () -> record.getOffsetTime(2));
    Assertions.assertEquals(fallback, record.getOffsetTime(1, fallback));
    Assertions.assertNull(record.getOffsetTime(1, null));
    Assertions.assertEquals(fallback, record.getOffsetTime(2, fallback));
    Assertions.assertNull(record.getOffsetTime(2, null));
  }

  @Test
  public void test_getOffsetDateTime() {
    var record = new CsvRecord(new String[] { "2024-02-29T12:34:56+02:00", null, "invalid" });
    var expected = OffsetDateTime.parse("2024-02-29T12:34:56+02:00");
    var fallback = OffsetDateTime.parse("2000-01-01T00:00Z");
    Assertions.assertEquals(expected, record.getOffsetDateTimeReq(0));
    Assertions.assertEquals(expected, record.getOffsetDateTime(0));
    Assertions.assertEquals(expected, record.getOffsetDateTime(0, fallback));
    assertFailedGet("getOffsetDateTimeReq", 1, null, () -> record.getOffsetDateTimeReq(1));
    Assertions.assertNull(record.getOffsetDateTime(1));
    assertFailedGet("getOffsetDateTimeReq", 2, DateTimeParseException.class, () -> record.getOffsetDateTimeReq(2));
    assertFailedGet("getOffsetDateTime", 2, DateTimeParseException.class, () -> record.getOffsetDateTime(2));
    Assertions.assertEquals(fallback, record.getOffsetDateTime(1, fallback));
    Assertions.assertNull(record.getOffsetDateTime(1, null));
    Assertions.assertEquals(fallback, record.getOffsetDateTime(2, fallback));
    Assertions.assertNull(record.getOffsetDateTime(2, null));
  }

  @Test
  public void test_getInstant() {
    var record = new CsvRecord(new String[] { "2024-02-29T12:34:56Z", null, "invalid" });
    var expected = Instant.parse("2024-02-29T12:34:56Z");
    var fallback = Instant.EPOCH;
    Assertions.assertEquals(expected, record.getInstantReq(0));
    Assertions.assertEquals(expected, record.getInstant(0));
    Assertions.assertEquals(expected, record.getInstant(0, fallback));
    assertFailedGet("getInstantReq", 1, null, () -> record.getInstantReq(1));
    Assertions.assertNull(record.getInstant(1));
    assertFailedGet("getInstantReq", 2, DateTimeParseException.class, () -> record.getInstantReq(2));
    assertFailedGet("getInstant", 2, DateTimeParseException.class, () -> record.getInstant(2));
    Assertions.assertEquals(fallback, record.getInstant(1, fallback));
    Assertions.assertNull(record.getInstant(1, null));
    Assertions.assertEquals(fallback, record.getInstant(2, fallback));
    Assertions.assertNull(record.getInstant(2, null));
  }

  @Test
  public void test_getDuration() {
    var record = new CsvRecord(new String[] { "PT1H30M", null, "invalid" });
    var expected = Duration.ofMinutes(90);
    var fallback = Duration.ZERO;
    Assertions.assertEquals(expected, record.getDurationReq(0));
    Assertions.assertEquals(expected, record.getDuration(0));
    Assertions.assertEquals(expected, record.getDuration(0, fallback));
    assertFailedGet("getDurationReq", 1, null, () -> record.getDurationReq(1));
    Assertions.assertNull(record.getDuration(1));
    assertFailedGet("getDurationReq", 2, DateTimeParseException.class, () -> record.getDurationReq(2));
    assertFailedGet("getDuration", 2, DateTimeParseException.class, () -> record.getDuration(2));
    Assertions.assertEquals(fallback, record.getDuration(1, fallback));
    Assertions.assertNull(record.getDuration(1, null));
    Assertions.assertEquals(fallback, record.getDuration(2, fallback));
    Assertions.assertNull(record.getDuration(2, null));
  }

  @Test
  public void test_getEnum() {
    var record = new CsvRecord(new String[] { "ACTIVE", null, "invalid" });
    var expected = Status.ACTIVE;
    var fallback = Status.INACTIVE;
    Assertions.assertEquals(expected, record.getEnumReq(0, Status.class));
    Assertions.assertEquals(expected, record.getEnum(0, Status.class));
    Assertions.assertEquals(expected, record.getEnum(0, Status.class, fallback));
    assertFailedGet("getEnumReq", 1, null, () -> record.getEnumReq(1, Status.class));
    Assertions.assertNull(record.getEnum(1, Status.class));
    assertFailedGet("getEnumReq", 2, IllegalArgumentException.class, () -> record.getEnumReq(2, Status.class));
    assertFailedGet("getEnum", 2, IllegalArgumentException.class, () -> record.getEnum(2, Status.class));
    Assertions.assertEquals(fallback, record.getEnum(1, Status.class, fallback));
    Assertions.assertNull(record.getEnum(1, Status.class, null));
    Assertions.assertEquals(fallback, record.getEnum(2, Status.class, fallback));
    Assertions.assertNull(record.getEnum(2, Status.class, null));
  }

  @Test
  public void test_getUUID() {
    var record = new CsvRecord(new String[] { "123e4567-e89b-12d3-a456-426614174000", null, "invalid" });
    var expected = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
    var fallback = new UUID(0, 0);
    Assertions.assertEquals(expected, record.getUUIDReq(0));
    Assertions.assertEquals(expected, record.getUUID(0));
    Assertions.assertEquals(expected, record.getUUID(0, fallback));
    assertFailedGet("getUUIDReq", 1, null, () -> record.getUUIDReq(1));
    Assertions.assertNull(record.getUUID(1));
    assertFailedGet("getUUIDReq", 2, IllegalArgumentException.class, () -> record.getUUIDReq(2));
    assertFailedGet("getUUID", 2, IllegalArgumentException.class, () -> record.getUUID(2));
    Assertions.assertEquals(fallback, record.getUUID(1, fallback));
    Assertions.assertNull(record.getUUID(1, null));
    Assertions.assertEquals(fallback, record.getUUID(2, fallback));
    Assertions.assertNull(record.getUUID(2, null));
  }

  @Test
  public void test_getValue() {
    var record = new CsvRecord(new String[] { "42", null });
    Assertions.assertEquals(Integer.valueOf(42), record.getValue(0, Integer::valueOf));
    Assertions.assertEquals("empty", record.getValue(1, v -> v == null ? "empty" : v));
  }

  @Test
  public void test_set_string() {
    var record = new CsvRecord(new String[1]);
    Assertions.assertSame(record, record.set(0, "abc"));
    Assertions.assertEquals("abc", record.getString(0));
    Assertions.assertSame(record, record.set(0, (String) null));
    Assertions.assertNull(record.getString(0));
  }

  @Test
  public void test_set_object() {
    var record = new CsvRecord(new String[1]);
    Assertions.assertSame(record, record.set(0, (Object) 42));
    Assertions.assertEquals("42", record.getString(0));
    Assertions.assertSame(record, record.set(0, (Object) null));
    Assertions.assertNull(record.getString(0));
  }

  @Test
  public void test_set_decimal() {
    var record = new CsvRecord(new String[1]);
    Assertions.assertSame(record, record.set(0, new BigDecimal("1E+3")));
    Assertions.assertEquals("1000", record.getString(0));
    Assertions.assertSame(record, record.set(0, (BigDecimal) null));
    Assertions.assertNull(record.getString(0));
  }

  @Test
  public void test_set_enum() {
    var record = new CsvRecord(new String[1]);
    Assertions.assertSame(record, record.set(0, Status.ACTIVE));
    Assertions.assertEquals("ACTIVE", record.getString(0));
    Assertions.assertSame(record, record.set(0, (Enum<?>) null));
    Assertions.assertNull(record.getString(0));
  }

  @Test
  public void test_set_sql_date() {
    var record = new CsvRecord(new String[1]);
    Assertions.assertSame(record, record.set(0, java.sql.Date.valueOf("2024-02-29")));
    Assertions.assertEquals("2024-02-29", record.getString(0));
    Assertions.assertSame(record, record.set(0, (java.sql.Date) null));
    Assertions.assertNull(record.getString(0));
  }

  @Test
  public void test_set_sql_time() {
    var record = new CsvRecord(new String[1]);
    Assertions.assertSame(record, record.set(0, java.sql.Time.valueOf("12:34:56")));
    Assertions.assertEquals("12:34:56", record.getString(0));
    Assertions.assertSame(record, record.set(0, (java.sql.Time) null));
    Assertions.assertNull(record.getString(0));
  }

  @Test
  public void test_set_sql_timestamp() {
    var record = new CsvRecord(new String[1]);
    Assertions.assertSame(record, record.set(0, java.sql.Timestamp.valueOf("2024-02-29 12:34:56")));
    Assertions.assertEquals("2024-02-29T12:34:56", record.getString(0));
    Assertions.assertSame(record, record.set(0, (java.sql.Timestamp) null));
    Assertions.assertNull(record.getString(0));
  }

  @Test
  public void test_set_util_date() {
    var record = new CsvRecord(new String[1]);
    Assertions.assertSame(record, record.set(0, java.util.Date.from(Instant.EPOCH)));
    Assertions.assertEquals("1970-01-01T00:00:00Z", record.getString(0));
    Assertions.assertSame(record, record.set(0, (java.util.Date) null));
    Assertions.assertNull(record.getString(0));
  }

  @Test
  public void test_toString() {
    var record = new CsvRecord(new String[] { "abc", "a,b", "a\"b" });
    Assertions.assertEquals("abc,\"a,b\",\"a\"\"b\"", record.toString());
  }

  private static void assertFailedGet(String method, int index, Class<? extends Throwable> cause,
      org.junit.jupiter.api.function.Executable executable) {
    var ex = Assertions.assertThrows(IllegalStateException.class, executable);
    Assertions.assertEquals("Failed to " + method + "('" + index + "')", ex.getMessage());
    if (cause == null) {
      Assertions.assertNull(ex.getCause());
    } else {
      Assertions.assertInstanceOf(cause, ex.getCause());
    }
  }
}
