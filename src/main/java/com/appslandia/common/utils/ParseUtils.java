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

import com.appslandia.common.base.BoolFormatException;

/**
 *
 * @author Loc Ha
 *
 */
public class ParseUtils {

  // Boolean

  public static boolean parseBool(String value) throws BoolFormatException {
    Arguments.notNull(value);
    if (isTrueValue(value)) {
      return true;
    }

    if (isFalseValue(value)) {
      return false;
    }

    throw new BoolFormatException(value);
  }

  public static boolean parseBool(String value, boolean ifNullOrInvalid) {
    if (value == null) {
      return ifNullOrInvalid;
    }
    try {
      return parseBool(value);

    } catch (BoolFormatException ex) {
      return ifNullOrInvalid;
    }
  }

  public static Boolean parseBoolOpt(String value, Boolean ifNullOrInvalid) {
    if (value == null) {
      return ifNullOrInvalid;
    }
    try {
      return parseBool(value);

    } catch (BoolFormatException ex) {
      return ifNullOrInvalid;
    }
  }

  // Byte

  public static byte parseByte(String value) throws NumberFormatException {
    Arguments.notNull(value);
    return Byte.parseByte(value);
  }

  public static byte parseByte(String value, byte ifNullOrInvalid) {
    if (value == null) {
      return ifNullOrInvalid;
    }
    try {
      return parseByte(value);

    } catch (NumberFormatException ex) {
      return ifNullOrInvalid;
    }
  }

  public static Byte parseByteOpt(String value, Byte ifNullOrInvalid) {
    if (value == null) {
      return ifNullOrInvalid;
    }
    try {
      return parseByte(value);

    } catch (NumberFormatException ex) {
      return ifNullOrInvalid;
    }
  }

  // Short

  public static short parseShort(String value) throws NumberFormatException {
    Arguments.notNull(value);
    return Short.parseShort(value);
  }

  public static short parseShort(String value, short ifNullOrInvalid) {
    if (value == null) {
      return ifNullOrInvalid;
    }
    try {
      return parseShort(value);

    } catch (NumberFormatException ex) {
      return ifNullOrInvalid;
    }
  }

  public static Short parseShortOpt(String value, Short ifNullOrInvalid) {
    if (value == null) {
      return ifNullOrInvalid;
    }
    try {
      return parseShort(value);

    } catch (NumberFormatException ex) {
      return ifNullOrInvalid;
    }
  }

  // Integer

  public static int parseInt(String value) throws NumberFormatException {
    Arguments.notNull(value);
    return Integer.parseInt(value);
  }

  public static int parseInt(String value, int ifNullOrInvalid) {
    if (value == null) {
      return ifNullOrInvalid;
    }
    try {
      return parseInt(value);

    } catch (NumberFormatException ex) {
      return ifNullOrInvalid;
    }
  }

  public static Integer parseIntOpt(String value, Integer ifNullOrInvalid) {
    if (value == null) {
      return ifNullOrInvalid;
    }
    try {
      return parseInt(value);

    } catch (NumberFormatException ex) {
      return ifNullOrInvalid;
    }
  }

  // Long

  public static long parseLong(String value) throws NumberFormatException {
    Arguments.notNull(value);
    return Long.parseLong(value);
  }

  public static long parseLong(String value, long ifNullOrInvalid) {
    if (value == null) {
      return ifNullOrInvalid;
    }
    try {
      return parseLong(value);

    } catch (NumberFormatException ex) {
      return ifNullOrInvalid;
    }
  }

  public static Long parseLongOpt(String value, Long ifNullOrInvalid) {
    if (value == null) {
      return ifNullOrInvalid;
    }
    try {
      return parseLong(value);

    } catch (NumberFormatException ex) {
      return ifNullOrInvalid;
    }
  }

  // Float

  public static float parseFloat(String value) throws NumberFormatException {
    Arguments.notNull(value);
    return Float.parseFloat(value);
  }

  public static float parseFloat(String value, float ifNullOrInvalid) {
    if (value == null) {
      return ifNullOrInvalid;
    }
    try {
      return parseFloat(value);

    } catch (NumberFormatException ex) {
      return ifNullOrInvalid;
    }
  }

  public static Float parseFloatOpt(String value, Float ifNullOrInvalid) {
    if (value == null) {
      return ifNullOrInvalid;
    }
    try {
      return parseFloat(value);

    } catch (NumberFormatException ex) {
      return ifNullOrInvalid;
    }
  }

  // Double

  public static double parseDouble(String value) throws NumberFormatException {
    Arguments.notNull(value);
    return Double.parseDouble(value);
  }

  public static double parseDouble(String value, double ifNullOrInvalid) {
    if (value == null) {
      return ifNullOrInvalid;
    }
    try {
      return parseDouble(value);

    } catch (NumberFormatException ex) {
      return ifNullOrInvalid;
    }
  }

  public static Double parseDoubleOpt(String value, Double ifNullOrInvalid) {
    if (value == null) {
      return ifNullOrInvalid;
    }
    try {
      return parseDouble(value);

    } catch (NumberFormatException ex) {
      return ifNullOrInvalid;
    }
  }

  // BigDecimal

  public static BigDecimal parseDecimal(String value) throws NumberFormatException {
    return (value != null) ? new BigDecimal(value) : null;
  }

  public static BigDecimal parseDecimal(String value, BigDecimal ifNullOrInvalid) {
    if (value == null) {
      return ifNullOrInvalid;
    }
    try {
      return new BigDecimal(value);

    } catch (NumberFormatException ex) {
      return ifNullOrInvalid;
    }
  }

  // LocalDate

  public static LocalDate parseLocalDate(String value) throws DateTimeParseException {
    if (value == null) {
      return null;
    }
    return LocalDate.parse(value);
  }

  public static LocalDate parseLocalDate(String value, LocalDate ifNullOrInvalid) {
    if (value == null) {
      return ifNullOrInvalid;
    }
    try {
      return LocalDate.parse(value);
    } catch (DateTimeParseException ex) {
      return ifNullOrInvalid;
    }
  }

  // LocalTime

  public static LocalTime parseLocalTime(String value) throws DateTimeParseException {
    if (value == null) {
      return null;
    }
    return LocalTime.parse(value);
  }

  public static LocalTime parseLocalTime(String value, LocalTime ifNullOrInvalid) {
    if (value == null) {
      return ifNullOrInvalid;
    }
    try {
      return LocalTime.parse(value);
    } catch (DateTimeParseException ex) {
      return ifNullOrInvalid;
    }
  }

  // LocalDateTime

  public static LocalDateTime parseLocalDateTime(String value) throws DateTimeParseException {
    if (value == null) {
      return null;
    }
    return LocalDateTime.parse(value);
  }

  public static LocalDateTime parseLocalDateTime(String value, LocalDateTime ifNullOrInvalid) {
    if (value == null) {
      return ifNullOrInvalid;
    }
    try {
      return LocalDateTime.parse(value);
    } catch (DateTimeParseException ex) {
      return ifNullOrInvalid;
    }
  }

  // YearMonth

  public static YearMonth parseYearMonth(String value) throws DateTimeParseException {
    if (value == null) {
      return null;
    }
    return YearMonth.parse(value);
  }

  public static YearMonth parseYearMonth(String value, YearMonth ifNullOrInvalid) {
    if (value == null) {
      return ifNullOrInvalid;
    }
    try {
      return YearMonth.parse(value);
    } catch (DateTimeParseException ex) {
      return ifNullOrInvalid;
    }
  }

  // OffsetTime

  public static OffsetTime parseOffsetTime(String value) throws DateTimeParseException {
    if (value == null) {
      return null;
    }
    return OffsetTime.parse(value);
  }

  public static OffsetTime parseOffsetTime(String value, OffsetTime ifNullOrInvalid) {
    if (value == null) {
      return ifNullOrInvalid;
    }
    try {
      return OffsetTime.parse(value);
    } catch (DateTimeParseException ex) {
      return ifNullOrInvalid;
    }
  }

  // OffsetDateTime

  public static OffsetDateTime parseOffsetDateTime(String value) throws DateTimeParseException {
    if (value == null) {
      return null;
    }
    return OffsetDateTime.parse(value);
  }

  public static OffsetDateTime parseOffsetDateTime(String value, OffsetDateTime ifNullOrInvalid) {
    if (value == null) {
      return ifNullOrInvalid;
    }
    try {
      return OffsetDateTime.parse(value);
    } catch (DateTimeParseException ex) {
      return ifNullOrInvalid;
    }
  }

  // Instant

  public static Instant parseInstant(String value) throws DateTimeParseException {
    return (value != null) ? Instant.parse(value) : null;
  }

  public static Instant parseInstant(String value, Instant ifNullOrInvalid) {
    if (value == null) {
      return ifNullOrInvalid;
    }
    try {
      return Instant.parse(value);
    } catch (DateTimeParseException ex) {
      return ifNullOrInvalid;
    }
  }

  // Duration

  public static Duration parseDuration(String value) throws DateTimeParseException {
    return (value != null) ? Duration.parse(value) : null;
  }

  public static Duration parseDuration(String value, Duration ifNullOrInvalid) {
    if (value == null) {
      return ifNullOrInvalid;
    }
    try {
      return Duration.parse(value);

    } catch (DateTimeParseException ex) {
      return ifNullOrInvalid;
    }
  }

  // Enum

  public static <T extends Enum<T>> T parseEnum(String value, Class<T> enumType) throws IllegalArgumentException {
    Arguments.notNull(enumType);

    if (value == null) {
      return null;
    }
    for (var constant : enumType.getEnumConstants()) {
      if (constant.name().equalsIgnoreCase(value)) {
        return constant;
      }
    }
    throw new IllegalArgumentException(STR.fmt("Failed to parse {} from '{}'.", enumType, value));
  }

  public static <T extends Enum<T>> T parseEnum(String value, Class<T> enumType, T ifNullOrInvalid) {
    Arguments.notNull(enumType);

    if (value == null) {
      return ifNullOrInvalid;
    }
    try {
      return parseEnum(value, enumType);

    } catch (IllegalArgumentException ex) {
      return ifNullOrInvalid;
    }
  }

  // UUID

  public static UUID parseUUID(String value) throws IllegalArgumentException {
    return (value != null) ? UUID.fromString(value) : null;
  }

  public static UUID parseUUID(String value, UUID ifNullOrInvalid) {
    if (value == null) {
      return ifNullOrInvalid;
    }
    try {
      return UUID.fromString(value);

    } catch (IllegalArgumentException ex) {
      return ifNullOrInvalid;
    }
  }

  // Boolean values

  public static boolean isTrueValue(String value) {
    return "true".equalsIgnoreCase(value) || "t".equalsIgnoreCase(value) || "yes".equalsIgnoreCase(value)
        || "y".equalsIgnoreCase(value) || "1".equals(value);
  }

  public static boolean isFalseValue(String value) {
    return "false".equalsIgnoreCase(value) || "f".equalsIgnoreCase(value) || "no".equalsIgnoreCase(value)
        || "n".equalsIgnoreCase(value) || "0".equals(value);
  }
}
