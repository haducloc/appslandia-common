// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.utils;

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
public class ParseUtilsTest {
  private enum Status {
    ACTIVE, INACTIVE
  }

  @Test
  public void test_parseBool_true() {
    for (var value : new String[] { "true", "TRUE", "t", "T", "yes", "YES", "y", "Y", "1" }) {
      Assertions.assertTrue(ParseUtils.isTrueValue(value));
      Assertions.assertFalse(ParseUtils.isFalseValue(value));
      Assertions.assertTrue(ParseUtils.parseBool(value));
      Assertions.assertTrue(ParseUtils.parseBool(value, false));
      Assertions.assertEquals(Boolean.TRUE, ParseUtils.parseBoolOpt(value, null));
    }
  }

  @Test
  public void test_parseBool_false() {
    for (var value : new String[] { "false", "FALSE", "f", "F", "no", "NO", "n", "N", "0" }) {
      Assertions.assertTrue(ParseUtils.isFalseValue(value));
      Assertions.assertFalse(ParseUtils.isTrueValue(value));
      Assertions.assertFalse(ParseUtils.parseBool(value));
      Assertions.assertFalse(ParseUtils.parseBool(value, true));
      Assertions.assertEquals(Boolean.FALSE, ParseUtils.parseBoolOpt(value, null));
    }
  }

  @Test
  public void test_parseBool_invalid() {
    for (var value : new String[] { "", " ", " true ", "2", "invalid" }) {
      Assertions.assertFalse(ParseUtils.isTrueValue(value));
      Assertions.assertFalse(ParseUtils.isFalseValue(value));
      Assertions.assertThrows(BoolFormatException.class, () -> ParseUtils.parseBool(value));
      Assertions.assertTrue(ParseUtils.parseBool(value, true));
      Assertions.assertFalse(ParseUtils.parseBool(value, false));
      Assertions.assertEquals(Boolean.TRUE, ParseUtils.parseBoolOpt(value, true));
      Assertions.assertNull(ParseUtils.parseBoolOpt(value, null));
    }
  }

  @Test
  public void test_parseBool_null() {
    Assertions.assertFalse(ParseUtils.isTrueValue(null));
    Assertions.assertFalse(ParseUtils.isFalseValue(null));
    Assertions.assertTrue(ParseUtils.parseBool(null, true));
    Assertions.assertFalse(ParseUtils.parseBool(null, false));
    Assertions.assertEquals(Boolean.FALSE, ParseUtils.parseBoolOpt(null, false));
    Assertions.assertNull(ParseUtils.parseBoolOpt(null, null));
  }

  @Test
  public void test_parseByte() {
    Assertions.assertEquals((byte) 12, ParseUtils.parseByte("12"));
    Assertions.assertEquals((byte) 12, ParseUtils.parseByte("12", (byte) 7));
    Assertions.assertEquals(Byte.valueOf((byte) 12), ParseUtils.parseByteOpt("12", null));
    Assertions.assertEquals(Byte.valueOf((byte) 12), ParseUtils.parseByteOpt("12", (byte) 7));
    Assertions.assertEquals((byte) 0, ParseUtils.parseByte("0"));
  }

  @Test
  public void test_parseByte_invalid() {
    for (var value : new String[] { "", " ", "invalid", "12.5", " 12 " }) {
      Assertions.assertThrows(NumberFormatException.class, () -> ParseUtils.parseByte(value));
      Assertions.assertEquals((byte) 7, ParseUtils.parseByte(value, (byte) 7));
      Assertions.assertEquals(Byte.valueOf((byte) 7), ParseUtils.parseByteOpt(value, (byte) 7));
      Assertions.assertNull(ParseUtils.parseByteOpt(value, null));
    }
  }

  @Test
  public void test_parseByte_null() {
    Assertions.assertEquals((byte) 7, ParseUtils.parseByte(null, (byte) 7));
    Assertions.assertEquals(Byte.valueOf((byte) 7), ParseUtils.parseByteOpt(null, (byte) 7));
    Assertions.assertNull(ParseUtils.parseByteOpt(null, null));
  }

  @Test
  public void test_parseByte_range() {
    Assertions.assertEquals(Byte.MIN_VALUE, ParseUtils.parseByte("-128"));
    Assertions.assertEquals(Byte.MAX_VALUE, ParseUtils.parseByte("127"));
    for (var value : new String[] { "-129", "128" }) {
      Assertions.assertThrows(NumberFormatException.class, () -> ParseUtils.parseByte(value));
      Assertions.assertEquals((byte) 7, ParseUtils.parseByte(value, (byte) 7));
      Assertions.assertEquals(Byte.valueOf((byte) 7), ParseUtils.parseByteOpt(value, (byte) 7));
      Assertions.assertNull(ParseUtils.parseByteOpt(value, null));
    }
  }

  @Test
  public void test_parseShort() {
    Assertions.assertEquals((short) 12, ParseUtils.parseShort("12"));
    Assertions.assertEquals((short) 12, ParseUtils.parseShort("12", (short) 7));
    Assertions.assertEquals(Short.valueOf((short) 12), ParseUtils.parseShortOpt("12", null));
    Assertions.assertEquals(Short.valueOf((short) 12), ParseUtils.parseShortOpt("12", (short) 7));
    Assertions.assertEquals((short) 0, ParseUtils.parseShort("0"));
  }

  @Test
  public void test_parseShort_invalid() {
    for (var value : new String[] { "", " ", "invalid", "12.5", " 12 " }) {
      Assertions.assertThrows(NumberFormatException.class, () -> ParseUtils.parseShort(value));
      Assertions.assertEquals((short) 7, ParseUtils.parseShort(value, (short) 7));
      Assertions.assertEquals(Short.valueOf((short) 7), ParseUtils.parseShortOpt(value, (short) 7));
      Assertions.assertNull(ParseUtils.parseShortOpt(value, null));
    }
  }

  @Test
  public void test_parseShort_null() {
    Assertions.assertEquals((short) 7, ParseUtils.parseShort(null, (short) 7));
    Assertions.assertEquals(Short.valueOf((short) 7), ParseUtils.parseShortOpt(null, (short) 7));
    Assertions.assertNull(ParseUtils.parseShortOpt(null, null));
  }

  @Test
  public void test_parseShort_range() {
    Assertions.assertEquals(Short.MIN_VALUE, ParseUtils.parseShort("-32768"));
    Assertions.assertEquals(Short.MAX_VALUE, ParseUtils.parseShort("32767"));
    for (var value : new String[] { "-32769", "32768" }) {
      Assertions.assertThrows(NumberFormatException.class, () -> ParseUtils.parseShort(value));
      Assertions.assertEquals((short) 7, ParseUtils.parseShort(value, (short) 7));
      Assertions.assertEquals(Short.valueOf((short) 7), ParseUtils.parseShortOpt(value, (short) 7));
      Assertions.assertNull(ParseUtils.parseShortOpt(value, null));
    }
  }

  @Test
  public void test_parseInt() {
    Assertions.assertEquals(12, ParseUtils.parseInt("12"));
    Assertions.assertEquals(12, ParseUtils.parseInt("12", 7));
    Assertions.assertEquals(Integer.valueOf(12), ParseUtils.parseIntOpt("12", null));
    Assertions.assertEquals(Integer.valueOf(12), ParseUtils.parseIntOpt("12", 7));
    Assertions.assertEquals(0, ParseUtils.parseInt("0"));
  }

  @Test
  public void test_parseInt_invalid() {
    for (var value : new String[] { "", " ", "invalid", "12.5", " 12 " }) {
      Assertions.assertThrows(NumberFormatException.class, () -> ParseUtils.parseInt(value));
      Assertions.assertEquals(7, ParseUtils.parseInt(value, 7));
      Assertions.assertEquals(Integer.valueOf(7), ParseUtils.parseIntOpt(value, 7));
      Assertions.assertNull(ParseUtils.parseIntOpt(value, null));
    }
  }

  @Test
  public void test_parseInt_null() {
    Assertions.assertEquals(7, ParseUtils.parseInt(null, 7));
    Assertions.assertEquals(Integer.valueOf(7), ParseUtils.parseIntOpt(null, 7));
    Assertions.assertNull(ParseUtils.parseIntOpt(null, null));
  }

  @Test
  public void test_parseInt_range() {
    Assertions.assertEquals(Integer.MIN_VALUE, ParseUtils.parseInt("-2147483648"));
    Assertions.assertEquals(Integer.MAX_VALUE, ParseUtils.parseInt("2147483647"));
    for (var value : new String[] { "-2147483649", "2147483648" }) {
      Assertions.assertThrows(NumberFormatException.class, () -> ParseUtils.parseInt(value));
      Assertions.assertEquals(7, ParseUtils.parseInt(value, 7));
      Assertions.assertEquals(Integer.valueOf(7), ParseUtils.parseIntOpt(value, 7));
      Assertions.assertNull(ParseUtils.parseIntOpt(value, null));
    }
  }

  @Test
  public void test_parseLong() {
    Assertions.assertEquals(12L, ParseUtils.parseLong("12"));
    Assertions.assertEquals(12L, ParseUtils.parseLong("12", 7L));
    Assertions.assertEquals(Long.valueOf(12L), ParseUtils.parseLongOpt("12", null));
    Assertions.assertEquals(Long.valueOf(12L), ParseUtils.parseLongOpt("12", 7L));
    Assertions.assertEquals(0L, ParseUtils.parseLong("0"));
  }

  @Test
  public void test_parseLong_invalid() {
    for (var value : new String[] { "", " ", "invalid", "12.5", " 12 " }) {
      Assertions.assertThrows(NumberFormatException.class, () -> ParseUtils.parseLong(value));
      Assertions.assertEquals(7L, ParseUtils.parseLong(value, 7L));
      Assertions.assertEquals(Long.valueOf(7L), ParseUtils.parseLongOpt(value, 7L));
      Assertions.assertNull(ParseUtils.parseLongOpt(value, null));
    }
  }

  @Test
  public void test_parseLong_null() {
    Assertions.assertEquals(7L, ParseUtils.parseLong(null, 7L));
    Assertions.assertEquals(Long.valueOf(7L), ParseUtils.parseLongOpt(null, 7L));
    Assertions.assertNull(ParseUtils.parseLongOpt(null, null));
  }

  @Test
  public void test_parseLong_range() {
    Assertions.assertEquals(Long.MIN_VALUE, ParseUtils.parseLong("-9223372036854775808"));
    Assertions.assertEquals(Long.MAX_VALUE, ParseUtils.parseLong("9223372036854775807"));
    for (var value : new String[] { "-9223372036854775809", "9223372036854775808" }) {
      Assertions.assertThrows(NumberFormatException.class, () -> ParseUtils.parseLong(value));
      Assertions.assertEquals(7L, ParseUtils.parseLong(value, 7L));
      Assertions.assertEquals(Long.valueOf(7L), ParseUtils.parseLongOpt(value, 7L));
      Assertions.assertNull(ParseUtils.parseLongOpt(value, null));
    }
  }

  @Test
  public void test_parseFloat() {
    Assertions.assertEquals(12.5f, ParseUtils.parseFloat("12.5"));
    Assertions.assertEquals(12.5f, ParseUtils.parseFloat("12.5", 7f));
    Assertions.assertEquals(Float.valueOf(12.5f), ParseUtils.parseFloatOpt("12.5", null));
    Assertions.assertEquals(Float.valueOf(12.5f), ParseUtils.parseFloatOpt("12.5", 7f));
    Assertions.assertEquals(0f, ParseUtils.parseFloat("0"));
  }

  @Test
  public void test_parseFloat_invalid() {
    for (var value : new String[] { "", " ", "invalid" }) {
      Assertions.assertThrows(NumberFormatException.class, () -> ParseUtils.parseFloat(value));
      Assertions.assertEquals(7f, ParseUtils.parseFloat(value, 7f));
      Assertions.assertEquals(Float.valueOf(7f), ParseUtils.parseFloatOpt(value, 7f));
      Assertions.assertNull(ParseUtils.parseFloatOpt(value, null));
    }
  }

  @Test
  public void test_parseFloat_null() {
    Assertions.assertEquals(7f, ParseUtils.parseFloat(null, 7f));
    Assertions.assertEquals(Float.valueOf(7f), ParseUtils.parseFloatOpt(null, 7f));
    Assertions.assertNull(ParseUtils.parseFloatOpt(null, null));
  }

  @Test
  public void test_parseFloat_non_finite() {
    var values = new String[] { "NaN", "Infinity", "-Infinity", "1e1000" };
    var expected = new float[] { Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY };
    for (int i = 0; i < values.length; i++) {
      Assertions.assertEquals(expected[i], ParseUtils.parseFloat(values[i]));
      Assertions.assertEquals(expected[i], ParseUtils.parseFloat(values[i], 7f));
      Assertions.assertEquals(Float.valueOf(expected[i]), ParseUtils.parseFloatOpt(values[i], null));
      Assertions.assertEquals(Float.valueOf(expected[i]), ParseUtils.parseFloatOpt(values[i], 7f));
    }
  }

  @Test
  public void test_parseDouble() {
    Assertions.assertEquals(12.5d, ParseUtils.parseDouble("12.5"));
    Assertions.assertEquals(12.5d, ParseUtils.parseDouble("12.5", 7d));
    Assertions.assertEquals(Double.valueOf(12.5d), ParseUtils.parseDoubleOpt("12.5", null));
    Assertions.assertEquals(Double.valueOf(12.5d), ParseUtils.parseDoubleOpt("12.5", 7d));
    Assertions.assertEquals(0d, ParseUtils.parseDouble("0"));
  }

  @Test
  public void test_parseDouble_invalid() {
    for (var value : new String[] { "", " ", "invalid" }) {
      Assertions.assertThrows(NumberFormatException.class, () -> ParseUtils.parseDouble(value));
      Assertions.assertEquals(7d, ParseUtils.parseDouble(value, 7d));
      Assertions.assertEquals(Double.valueOf(7d), ParseUtils.parseDoubleOpt(value, 7d));
      Assertions.assertNull(ParseUtils.parseDoubleOpt(value, null));
    }
  }

  @Test
  public void test_parseDouble_null() {
    Assertions.assertEquals(7d, ParseUtils.parseDouble(null, 7d));
    Assertions.assertEquals(Double.valueOf(7d), ParseUtils.parseDoubleOpt(null, 7d));
    Assertions.assertNull(ParseUtils.parseDoubleOpt(null, null));
  }

  @Test
  public void test_parseDouble_non_finite() {
    var values = new String[] { "NaN", "Infinity", "-Infinity", "1e1000" };
    var expected = new double[] { Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY,
        Double.POSITIVE_INFINITY };
    for (int i = 0; i < values.length; i++) {
      Assertions.assertEquals(expected[i], ParseUtils.parseDouble(values[i]));
      Assertions.assertEquals(expected[i], ParseUtils.parseDouble(values[i], 7d));
      Assertions.assertEquals(Double.valueOf(expected[i]), ParseUtils.parseDoubleOpt(values[i], null));
      Assertions.assertEquals(Double.valueOf(expected[i]), ParseUtils.parseDoubleOpt(values[i], 7d));
    }
  }

  @Test
  public void test_parseDecimal() {
    var expected = new BigDecimal("123.450");
    var fallback = BigDecimal.ZERO;
    Assertions.assertEquals(expected, ParseUtils.parseDecimal("123.450"));
    Assertions.assertEquals(expected, ParseUtils.parseDecimal("123.450", fallback));
    Assertions.assertNull(ParseUtils.parseDecimal(null));
    Assertions.assertEquals(fallback, ParseUtils.parseDecimal(null, fallback));
    Assertions.assertNull(ParseUtils.parseDecimal(null, null));
  }

  @Test
  public void test_parseDecimal_invalid() {
    var fallback = BigDecimal.ZERO;
    for (var value : new String[] { "", " ", "invalid" }) {
      Assertions.assertThrows(NumberFormatException.class, () -> ParseUtils.parseDecimal(value));
      Assertions.assertEquals(fallback, ParseUtils.parseDecimal(value, fallback));
      Assertions.assertNull(ParseUtils.parseDecimal(value, null));
    }
  }

  @Test
  public void test_parseLocalDate() {
    var expected = LocalDate.of(2024, 2, 29);
    var fallback = LocalDate.of(2000, 1, 1);
    Assertions.assertEquals(expected, ParseUtils.parseLocalDate("2024-02-29"));
    Assertions.assertEquals(expected, ParseUtils.parseLocalDate("2024-02-29", fallback));
    Assertions.assertNull(ParseUtils.parseLocalDate(null));
    Assertions.assertEquals(fallback, ParseUtils.parseLocalDate(null, fallback));
    Assertions.assertNull(ParseUtils.parseLocalDate(null, null));
  }

  @Test
  public void test_parseLocalDate_invalid() {
    var fallback = LocalDate.of(2000, 1, 1);
    for (var value : new String[] { "", " ", "2023-02-29" }) {
      Assertions.assertThrows(DateTimeParseException.class, () -> ParseUtils.parseLocalDate(value));
      Assertions.assertEquals(fallback, ParseUtils.parseLocalDate(value, fallback));
      Assertions.assertNull(ParseUtils.parseLocalDate(value, null));
    }
  }

  @Test
  public void test_parseLocalTime() {
    var expected = LocalTime.of(13, 45, 12);
    var fallback = LocalTime.MIDNIGHT;
    Assertions.assertEquals(expected, ParseUtils.parseLocalTime("13:45:12"));
    Assertions.assertEquals(expected, ParseUtils.parseLocalTime("13:45:12", fallback));
    Assertions.assertNull(ParseUtils.parseLocalTime(null));
    Assertions.assertEquals(fallback, ParseUtils.parseLocalTime(null, fallback));
    Assertions.assertNull(ParseUtils.parseLocalTime(null, null));
  }

  @Test
  public void test_parseLocalTime_invalid() {
    var fallback = LocalTime.MIDNIGHT;
    for (var value : new String[] { "", " ", "25:00" }) {
      Assertions.assertThrows(DateTimeParseException.class, () -> ParseUtils.parseLocalTime(value));
      Assertions.assertEquals(fallback, ParseUtils.parseLocalTime(value, fallback));
      Assertions.assertNull(ParseUtils.parseLocalTime(value, null));
    }
  }

  @Test
  public void test_parseLocalDateTime() {
    var expected = LocalDateTime.of(2024, 2, 29, 13, 45, 12);
    var fallback = LocalDateTime.of(2000, 1, 1, 0, 0);
    Assertions.assertEquals(expected, ParseUtils.parseLocalDateTime("2024-02-29T13:45:12"));
    Assertions.assertEquals(expected, ParseUtils.parseLocalDateTime("2024-02-29T13:45:12", fallback));
    Assertions.assertNull(ParseUtils.parseLocalDateTime(null));
    Assertions.assertEquals(fallback, ParseUtils.parseLocalDateTime(null, fallback));
    Assertions.assertNull(ParseUtils.parseLocalDateTime(null, null));
  }

  @Test
  public void test_parseLocalDateTime_invalid() {
    var fallback = LocalDateTime.of(2000, 1, 1, 0, 0);
    for (var value : new String[] { "", " ", "2024-02-30T13:45:12" }) {
      Assertions.assertThrows(DateTimeParseException.class, () -> ParseUtils.parseLocalDateTime(value));
      Assertions.assertEquals(fallback, ParseUtils.parseLocalDateTime(value, fallback));
      Assertions.assertNull(ParseUtils.parseLocalDateTime(value, null));
    }
  }

  @Test
  public void test_parseYearMonth() {
    var expected = YearMonth.of(2024, 2);
    var fallback = YearMonth.of(2000, 1);
    Assertions.assertEquals(expected, ParseUtils.parseYearMonth("2024-02"));
    Assertions.assertEquals(expected, ParseUtils.parseYearMonth("2024-02", fallback));
    Assertions.assertNull(ParseUtils.parseYearMonth(null));
    Assertions.assertEquals(fallback, ParseUtils.parseYearMonth(null, fallback));
    Assertions.assertNull(ParseUtils.parseYearMonth(null, null));
  }

  @Test
  public void test_parseYearMonth_invalid() {
    var fallback = YearMonth.of(2000, 1);
    for (var value : new String[] { "", " ", "2024-13" }) {
      Assertions.assertThrows(DateTimeParseException.class, () -> ParseUtils.parseYearMonth(value));
      Assertions.assertEquals(fallback, ParseUtils.parseYearMonth(value, fallback));
      Assertions.assertNull(ParseUtils.parseYearMonth(value, null));
    }
  }

  @Test
  public void test_parseOffsetTime() {
    var expected = OffsetTime.parse("13:45:12+02:00");
    var fallback = OffsetTime.parse("00:00Z");
    Assertions.assertEquals(expected, ParseUtils.parseOffsetTime("13:45:12+02:00"));
    Assertions.assertEquals(expected, ParseUtils.parseOffsetTime("13:45:12+02:00", fallback));
    Assertions.assertNull(ParseUtils.parseOffsetTime(null));
    Assertions.assertEquals(fallback, ParseUtils.parseOffsetTime(null, fallback));
    Assertions.assertNull(ParseUtils.parseOffsetTime(null, null));
  }

  @Test
  public void test_parseOffsetTime_invalid() {
    var fallback = OffsetTime.parse("00:00Z");
    for (var value : new String[] { "", " ", "13:45:12" }) {
      Assertions.assertThrows(DateTimeParseException.class, () -> ParseUtils.parseOffsetTime(value));
      Assertions.assertEquals(fallback, ParseUtils.parseOffsetTime(value, fallback));
      Assertions.assertNull(ParseUtils.parseOffsetTime(value, null));
    }
  }

  @Test
  public void test_parseOffsetDateTime() {
    var expected = OffsetDateTime.parse("2024-02-29T13:45:12+02:00");
    var fallback = OffsetDateTime.parse("2000-01-01T00:00Z");
    Assertions.assertEquals(expected, ParseUtils.parseOffsetDateTime("2024-02-29T13:45:12+02:00"));
    Assertions.assertEquals(expected, ParseUtils.parseOffsetDateTime("2024-02-29T13:45:12+02:00", fallback));
    Assertions.assertNull(ParseUtils.parseOffsetDateTime(null));
    Assertions.assertEquals(fallback, ParseUtils.parseOffsetDateTime(null, fallback));
    Assertions.assertNull(ParseUtils.parseOffsetDateTime(null, null));
  }

  @Test
  public void test_parseOffsetDateTime_invalid() {
    var fallback = OffsetDateTime.parse("2000-01-01T00:00Z");
    for (var value : new String[] { "", " ", "2024-02-29T13:45:12" }) {
      Assertions.assertThrows(DateTimeParseException.class, () -> ParseUtils.parseOffsetDateTime(value));
      Assertions.assertEquals(fallback, ParseUtils.parseOffsetDateTime(value, fallback));
      Assertions.assertNull(ParseUtils.parseOffsetDateTime(value, null));
    }
  }

  @Test
  public void test_parseInstant() {
    var expected = Instant.parse("2024-02-29T13:45:12Z");
    var fallback = Instant.EPOCH;
    Assertions.assertEquals(expected, ParseUtils.parseInstant("2024-02-29T13:45:12Z"));
    Assertions.assertEquals(expected, ParseUtils.parseInstant("2024-02-29T13:45:12Z", fallback));
    Assertions.assertNull(ParseUtils.parseInstant(null));
    Assertions.assertEquals(fallback, ParseUtils.parseInstant(null, fallback));
    Assertions.assertNull(ParseUtils.parseInstant(null, null));
  }

  @Test
  public void test_parseInstant_invalid() {
    var fallback = Instant.EPOCH;
    for (var value : new String[] { "", " ", "2024-02-29T13:45:12" }) {
      Assertions.assertThrows(DateTimeParseException.class, () -> ParseUtils.parseInstant(value));
      Assertions.assertEquals(fallback, ParseUtils.parseInstant(value, fallback));
      Assertions.assertNull(ParseUtils.parseInstant(value, null));
    }
  }

  @Test
  public void test_parseDuration() {
    var expected = Duration.ofMinutes(90);
    var fallback = Duration.ZERO;
    Assertions.assertEquals(expected, ParseUtils.parseDuration("PT1H30M"));
    Assertions.assertEquals(expected, ParseUtils.parseDuration("PT1H30M", fallback));
    Assertions.assertNull(ParseUtils.parseDuration(null));
    Assertions.assertEquals(fallback, ParseUtils.parseDuration(null, fallback));
    Assertions.assertNull(ParseUtils.parseDuration(null, null));
  }

  @Test
  public void test_parseDuration_invalid() {
    var fallback = Duration.ZERO;
    for (var value : new String[] { "", " ", "invalid" }) {
      Assertions.assertThrows(DateTimeParseException.class, () -> ParseUtils.parseDuration(value));
      Assertions.assertEquals(fallback, ParseUtils.parseDuration(value, fallback));
      Assertions.assertNull(ParseUtils.parseDuration(value, null));
    }
  }

  @Test
  public void test_parseUUID() {
    var expected = new UUID(0x123e4567e89b12d3L, 0xa456426614174000L);
    var fallback = new UUID(0L, 0L);
    Assertions.assertEquals(expected, ParseUtils.parseUUID("123e4567-e89b-12d3-a456-426614174000"));
    Assertions.assertEquals(expected, ParseUtils.parseUUID("123e4567-e89b-12d3-a456-426614174000", fallback));
    Assertions.assertNull(ParseUtils.parseUUID(null));
    Assertions.assertEquals(fallback, ParseUtils.parseUUID(null, fallback));
    Assertions.assertNull(ParseUtils.parseUUID(null, null));
  }

  @Test
  public void test_parseUUID_invalid() {
    var fallback = new UUID(0L, 0L);
    for (var value : new String[] { "", " ", "invalid" }) {
      Assertions.assertThrows(IllegalArgumentException.class, () -> ParseUtils.parseUUID(value));
      Assertions.assertEquals(fallback, ParseUtils.parseUUID(value, fallback));
      Assertions.assertNull(ParseUtils.parseUUID(value, null));
    }
  }

  @Test
  public void test_parseEnum() {
    Assertions.assertEquals(Status.ACTIVE, ParseUtils.parseEnum("ACTIVE", Status.class));
    Assertions.assertEquals(Status.ACTIVE, ParseUtils.parseEnum("active", Status.class));
    Assertions.assertEquals(Status.INACTIVE, ParseUtils.parseEnum("InAcTiVe", Status.class, Status.ACTIVE));
    Assertions.assertNull(ParseUtils.parseEnum(null, Status.class));
    Assertions.assertEquals(Status.ACTIVE, ParseUtils.parseEnum(null, Status.class, Status.ACTIVE));
    Assertions.assertNull(ParseUtils.parseEnum(null, Status.class, null));
  }

  @Test
  public void test_parseEnum_invalid() {
    for (var value : new String[] { "", " ", "unknown", " ACTIVE " }) {
      var ex = Assertions.assertThrows(IllegalArgumentException.class, () -> ParseUtils.parseEnum(value, Status.class));
      Assertions.assertEquals("Failed to parse " + Status.class + " from '" + value + "'.", ex.getMessage());
      Assertions.assertEquals(Status.INACTIVE, ParseUtils.parseEnum(value, Status.class, Status.INACTIVE));
      Assertions.assertNull(ParseUtils.parseEnum(value, Status.class, null));
    }
  }
}
