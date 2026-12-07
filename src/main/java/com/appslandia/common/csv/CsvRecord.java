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
import java.util.Arrays;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.appslandia.common.base.BaseEncoder;
import com.appslandia.common.base.BoolFormatException;
import com.appslandia.common.utils.Arguments;
import com.appslandia.common.utils.DecimalUtils;
import com.appslandia.common.utils.ParseUtils;
import com.appslandia.common.utils.STR;
import com.appslandia.common.utils.StringUtils;

/**
 *
 * @author Loc Ha
 *
 */
public class CsvRecord {

  final String[] values;

  public CsvRecord(String[] fieldValues) {
    values = Arguments.notNull(fieldValues);
  }

  public void applyProcessor(Function<String, String> processor, int... indexes) {
    Arguments.notNull(processor);
    Arguments.hasElements(indexes);

    for (int i : indexes) {
      Objects.checkIndex(i, values.length);
    }

    for (int i : indexes) {
      values[i] = processor.apply(values[i]);
    }
  }

  public int length() {
    return values.length;
  }

  // Zero Padding

  public String getIntZeroPadded(int index, int digits) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      return null;
    }
    try {
      var intVal = ParseUtils.parseInt(value);
      return StringUtils.zeroPadDigits(intVal, digits);

    } catch (NumberFormatException ex) {
      throw failedGet("getIntZeroPadded", index, ex);
    }
  }

  // String

  public String getStringReq(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      throw failedGet("getStringReq", index);
    }
    return value;
  }

  public String getString(int index) {
    Objects.checkIndex(index, values.length);
    return values[index];
  }

  public String getString(int index, String ifNull) {
    var value = getString(index);
    return (value != null) ? value : ifNull;
  }

  // Boolean

  public boolean getBool(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      throw failedGet("getBool", index);
    }
    try {
      return ParseUtils.parseBool(value);
    } catch (BoolFormatException ex) {
      throw failedGet("getBool", index, ex);
    }
  }

  public boolean getBool(int index, boolean ifNullOrInvalid) {
    var value = getString(index);
    return (value != null) ? ParseUtils.parseBool(value, ifNullOrInvalid) : ifNullOrInvalid;
  }

  public Boolean getBoolOpt(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      return null;
    }
    try {
      return ParseUtils.parseBool(value);
    } catch (BoolFormatException ex) {
      throw failedGet("getBoolOpt", index, ex);
    }
  }

  public Boolean getBoolOpt(int index, Boolean ifNullOrInvalid) {
    var value = getString(index);
    return (value != null) ? ParseUtils.parseBoolOpt(value, ifNullOrInvalid) : ifNullOrInvalid;
  }

  // Byte

  public byte getByte(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      throw failedGet("getByte", index);
    }
    try {
      return ParseUtils.parseByte(value);
    } catch (NumberFormatException ex) {
      throw failedGet("getByte", index, ex);
    }
  }

  public byte getByte(int index, byte ifNullOrInvalid) {
    var value = getString(index);
    return (value != null) ? ParseUtils.parseByte(value, ifNullOrInvalid) : ifNullOrInvalid;
  }

  public Byte getByteOpt(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      return null;
    }
    try {
      return ParseUtils.parseByte(value);
    } catch (NumberFormatException ex) {
      throw failedGet("getByteOpt", index, ex);
    }
  }

  public Byte getByteOpt(int index, Byte ifNullOrInvalid) {
    var value = getString(index);
    return (value != null) ? ParseUtils.parseByteOpt(value, ifNullOrInvalid) : ifNullOrInvalid;
  }

  // Short

  public short getShort(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      throw failedGet("getShort", index);
    }
    try {
      return ParseUtils.parseShort(value);
    } catch (NumberFormatException ex) {
      throw failedGet("getShort", index, ex);
    }
  }

  public short getShort(int index, short ifNullOrInvalid) {
    var value = getString(index);
    return (value != null) ? ParseUtils.parseShort(value, ifNullOrInvalid) : ifNullOrInvalid;
  }

  public Short getShortOpt(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      return null;
    }
    try {
      return ParseUtils.parseShort(value);
    } catch (NumberFormatException ex) {
      throw failedGet("getShortOpt", index, ex);
    }
  }

  public Short getShortOpt(int index, Short ifNullOrInvalid) {
    var value = getString(index);
    return (value != null) ? ParseUtils.parseShortOpt(value, ifNullOrInvalid) : ifNullOrInvalid;
  }

  // Integer

  public int getInt(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      throw failedGet("getInt", index);
    }
    try {
      return ParseUtils.parseInt(value);
    } catch (NumberFormatException ex) {
      throw failedGet("getInt", index, ex);
    }
  }

  public int getInt(int index, int ifNullOrInvalid) {
    var value = getString(index);
    return (value != null) ? ParseUtils.parseInt(value, ifNullOrInvalid) : ifNullOrInvalid;
  }

  public Integer getIntOpt(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      return null;
    }
    try {
      return ParseUtils.parseInt(value);
    } catch (NumberFormatException ex) {
      throw failedGet("getIntOpt", index, ex);
    }
  }

  public Integer getIntOpt(int index, Integer ifNullOrInvalid) {
    var value = getString(index);
    return (value != null) ? ParseUtils.parseIntOpt(value, ifNullOrInvalid) : ifNullOrInvalid;
  }

  // Long

  public long getLong(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      throw failedGet("getLong", index);
    }
    try {
      return ParseUtils.parseLong(value);
    } catch (NumberFormatException ex) {
      throw failedGet("getLong", index, ex);
    }
  }

  public long getLong(int index, long ifNullOrInvalid) {
    var value = getString(index);
    return (value != null) ? ParseUtils.parseLong(value, ifNullOrInvalid) : ifNullOrInvalid;
  }

  public Long getLongOpt(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      return null;
    }
    try {
      return ParseUtils.parseLong(value);
    } catch (NumberFormatException ex) {
      throw failedGet("getLongOpt", index, ex);
    }
  }

  public Long getLongOpt(int index, Long ifNullOrInvalid) {
    var value = getString(index);
    return (value != null) ? ParseUtils.parseLongOpt(value, ifNullOrInvalid) : ifNullOrInvalid;
  }

  // Float

  public float getFloat(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      throw failedGet("getFloat", index);
    }
    try {
      return ParseUtils.parseFloat(value);
    } catch (NumberFormatException ex) {
      throw failedGet("getFloat", index, ex);
    }
  }

  public float getFloat(int index, float ifNullOrInvalid) {
    var value = getString(index);
    return (value != null) ? ParseUtils.parseFloat(value, ifNullOrInvalid) : ifNullOrInvalid;
  }

  public Float getFloatOpt(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      return null;
    }
    try {
      return ParseUtils.parseFloat(value);
    } catch (NumberFormatException ex) {
      throw failedGet("getFloatOpt", index, ex);
    }
  }

  public Float getFloatOpt(int index, Float ifNullOrInvalid) {
    var value = getString(index);
    return (value != null) ? ParseUtils.parseFloatOpt(value, ifNullOrInvalid) : ifNullOrInvalid;
  }

  // Double

  public double getDouble(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      throw failedGet("getDouble", index);
    }
    try {
      return ParseUtils.parseDouble(value);
    } catch (NumberFormatException ex) {
      throw failedGet("getDouble", index, ex);
    }
  }

  public double getDouble(int index, double ifNullOrInvalid) {
    var value = getString(index);
    return (value != null) ? ParseUtils.parseDouble(value, ifNullOrInvalid) : ifNullOrInvalid;
  }

  public Double getDoubleOpt(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      return null;
    }
    try {
      return ParseUtils.parseDouble(value);
    } catch (NumberFormatException ex) {
      throw failedGet("getDoubleOpt", index, ex);
    }
  }

  public Double getDoubleOpt(int index, Double ifNullOrInvalid) {
    var value = getString(index);
    return (value != null) ? ParseUtils.parseDoubleOpt(value, ifNullOrInvalid) : ifNullOrInvalid;
  }

  // BigDecimal

  public BigDecimal getDecimalReq(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      throw failedGet("getDecimalReq", index);
    }
    try {
      return ParseUtils.parseDecimal(value);
    } catch (NumberFormatException ex) {
      throw failedGet("getDecimalReq", index, ex);
    }
  }

  public BigDecimal getDecimal(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      return null;
    }
    try {
      return ParseUtils.parseDecimal(value);
    } catch (NumberFormatException ex) {
      throw failedGet("getDecimal", index, ex);
    }
  }

  public BigDecimal getDecimal(int index, BigDecimal ifNullOrInvalid) {
    var value = getString(index);
    return (value != null) ? ParseUtils.parseDecimal(value, ifNullOrInvalid) : ifNullOrInvalid;
  }

  // LocalDate

  public LocalDate getLocalDateReq(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      throw failedGet("getLocalDateReq", index);
    }
    try {
      return ParseUtils.parseLocalDate(value);
    } catch (DateTimeParseException ex) {
      throw failedGet("getLocalDateReq", index, ex);
    }
  }

  public LocalDate getLocalDate(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      return null;
    }
    try {
      return ParseUtils.parseLocalDate(value);
    } catch (DateTimeParseException ex) {
      throw failedGet("getLocalDate", index, ex);
    }
  }

  public LocalDate getLocalDate(int index, LocalDate ifNullOrInvalid) {
    var value = getString(index);
    return (value != null) ? ParseUtils.parseLocalDate(value, ifNullOrInvalid) : ifNullOrInvalid;
  }

  // LocalTime

  public LocalTime getLocalTimeReq(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      throw failedGet("getLocalTimeReq", index);
    }
    try {
      return ParseUtils.parseLocalTime(value);
    } catch (DateTimeParseException ex) {
      throw failedGet("getLocalTimeReq", index, ex);
    }
  }

  public LocalTime getLocalTime(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      return null;
    }
    try {
      return ParseUtils.parseLocalTime(value);
    } catch (DateTimeParseException ex) {
      throw failedGet("getLocalTime", index, ex);
    }
  }

  public LocalTime getLocalTime(int index, LocalTime ifNullOrInvalid) {
    var value = getString(index);
    return (value != null) ? ParseUtils.parseLocalTime(value, ifNullOrInvalid) : ifNullOrInvalid;
  }

  // LocalDateTime

  public LocalDateTime getLocalDateTimeReq(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      throw failedGet("getLocalDateTimeReq", index);
    }
    try {
      return ParseUtils.parseLocalDateTime(value);
    } catch (DateTimeParseException ex) {
      throw failedGet("getLocalDateTimeReq", index, ex);
    }
  }

  public LocalDateTime getLocalDateTime(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      return null;
    }
    try {
      return ParseUtils.parseLocalDateTime(value);
    } catch (DateTimeParseException ex) {
      throw failedGet("getLocalDateTime", index, ex);
    }
  }

  public LocalDateTime getLocalDateTime(int index, LocalDateTime ifNullOrInvalid) {
    var value = getString(index);
    return (value != null) ? ParseUtils.parseLocalDateTime(value, ifNullOrInvalid) : ifNullOrInvalid;
  }

  // YearMonth

  public YearMonth getYearMonthReq(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      throw failedGet("getYearMonthReq", index);
    }
    try {
      return ParseUtils.parseYearMonth(value);
    } catch (DateTimeParseException ex) {
      throw failedGet("getYearMonthReq", index, ex);
    }
  }

  public YearMonth getYearMonth(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      return null;
    }
    try {
      return ParseUtils.parseYearMonth(value);
    } catch (DateTimeParseException ex) {
      throw failedGet("getYearMonth", index, ex);
    }
  }

  public YearMonth getYearMonth(int index, YearMonth ifNullOrInvalid) {
    var value = getString(index);
    return (value != null) ? ParseUtils.parseYearMonth(value, ifNullOrInvalid) : ifNullOrInvalid;
  }

  // OffsetTime

  public OffsetTime getOffsetTimeReq(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      throw failedGet("getOffsetTimeReq", index);
    }
    try {
      return ParseUtils.parseOffsetTime(value);
    } catch (DateTimeParseException ex) {
      throw failedGet("getOffsetTimeReq", index, ex);
    }
  }

  public OffsetTime getOffsetTime(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      return null;
    }
    try {
      return ParseUtils.parseOffsetTime(value);
    } catch (DateTimeParseException ex) {
      throw failedGet("getOffsetTime", index, ex);
    }
  }

  public OffsetTime getOffsetTime(int index, OffsetTime ifNullOrInvalid) {
    var value = getString(index);
    return (value != null) ? ParseUtils.parseOffsetTime(value, ifNullOrInvalid) : ifNullOrInvalid;
  }

  // OffsetDateTime

  public OffsetDateTime getOffsetDateTimeReq(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      throw failedGet("getOffsetDateTimeReq", index);
    }
    try {
      return ParseUtils.parseOffsetDateTime(value);
    } catch (DateTimeParseException ex) {
      throw failedGet("getOffsetDateTimeReq", index, ex);
    }
  }

  public OffsetDateTime getOffsetDateTime(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      return null;
    }
    try {
      return ParseUtils.parseOffsetDateTime(value);
    } catch (DateTimeParseException ex) {
      throw failedGet("getOffsetDateTime", index, ex);
    }
  }

  public OffsetDateTime getOffsetDateTime(int index, OffsetDateTime ifNullOrInvalid) {
    var value = getString(index);
    return (value != null) ? ParseUtils.parseOffsetDateTime(value, ifNullOrInvalid) : ifNullOrInvalid;
  }

  // Instant

  public Instant getInstantReq(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      throw failedGet("getInstantReq", index);
    }
    try {
      return ParseUtils.parseInstant(value);
    } catch (DateTimeParseException ex) {
      throw failedGet("getInstantReq", index, ex);
    }
  }

  public Instant getInstant(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      return null;
    }
    try {
      return ParseUtils.parseInstant(value);
    } catch (DateTimeParseException ex) {
      throw failedGet("getInstant", index, ex);
    }
  }

  public Instant getInstant(int index, Instant ifNullOrInvalid) {
    var value = getString(index);
    return (value != null) ? ParseUtils.parseInstant(value, ifNullOrInvalid) : ifNullOrInvalid;
  }

  // Duration

  public Duration getDurationReq(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      throw failedGet("getDurationReq", index);
    }
    try {
      return ParseUtils.parseDuration(value);
    } catch (DateTimeParseException ex) {
      throw failedGet("getDurationReq", index, ex);
    }
  }

  public Duration getDuration(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      return null;
    }
    try {
      return ParseUtils.parseDuration(value);
    } catch (DateTimeParseException ex) {
      throw failedGet("getDuration", index, ex);
    }
  }

  public Duration getDuration(int index, Duration ifNullOrInvalid) {
    var value = getString(index);
    return (value != null) ? ParseUtils.parseDuration(value, ifNullOrInvalid) : ifNullOrInvalid;
  }

  // Enum

  public <T extends Enum<T>> T getEnumReq(int index, Class<T> enumType) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      throw failedGet("getEnumReq", index);
    }
    try {
      return ParseUtils.parseEnum(value, enumType);
    } catch (IllegalArgumentException ex) {
      throw failedGet("getEnumReq", index, ex);
    }
  }

  public <T extends Enum<T>> T getEnum(int index, Class<T> enumType) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      return null;
    }
    try {
      return ParseUtils.parseEnum(value, enumType);
    } catch (IllegalArgumentException ex) {
      throw failedGet("getEnum", index, ex);
    }
  }

  public <T extends Enum<T>> T getEnum(int index, Class<T> enumType, T ifNullOrInvalid) {
    var value = getString(index);
    return ParseUtils.parseEnum(value, enumType, ifNullOrInvalid);
  }

  // UUID

  public UUID getUUIDReq(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      throw failedGet("getUUIDReq", index);
    }
    try {
      return ParseUtils.parseUUID(value);
    } catch (IllegalArgumentException ex) {
      throw failedGet("getUUIDReq", index, ex);
    }
  }

  public UUID getUUID(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      return null;
    }
    try {
      return ParseUtils.parseUUID(value);
    } catch (IllegalArgumentException ex) {
      throw failedGet("getUUID", index, ex);
    }
  }

  public UUID getUUID(int index, UUID ifNullOrInvalid) {
    var value = getString(index);
    return (value != null) ? ParseUtils.parseUUID(value, ifNullOrInvalid) : ifNullOrInvalid;
  }

  // Bytes

  public byte[] getBytesReq(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      throw failedGet("getBytesReq", index);
    }
    try {
      return BaseEncoder.BASE64.decode(value);

    } catch (IllegalArgumentException ex) {
      throw failedGet("getBytesReq", index, ex);
    }
  }

  public byte[] getBytes(int index) throws IllegalStateException {
    var value = getString(index);
    if (value == null) {
      return null;
    }
    try {
      return BaseEncoder.BASE64.decode(value);

    } catch (IllegalArgumentException ex) {
      throw failedGet("getBytes", index, ex);
    }
  }

  // Other

  public <T> T getValue(int index, Function<String, T> converter) {
    var value = getString(index);
    return converter.apply(value);
  }

  // Shared exception helpers

  private static IllegalStateException failedGet(String method, int index) {
    return new IllegalStateException(STR.fmt("Failed to {}('{}')", method, index));
  }

  private static IllegalStateException failedGet(String method, int index, Exception cause) {
    return new IllegalStateException(STR.fmt("Failed to {}('{}')", method, index), cause);
  }

  // Setters

  public CsvRecord set(int index, String value) {
    Objects.checkIndex(index, values.length);
    values[index] = value;
    return this;
  }

  public CsvRecord set(int index, Object value) {
    return switch (value) {
    case null -> set(index, (String) null);
    case Float v -> set(index, v);
    case Double v -> set(index, v);
    case BigDecimal v -> set(index, v);
    case Enum<?> v -> set(index, v);
    case java.sql.Date v -> set(index, v);
    case java.sql.Time v -> set(index, v);
    case java.sql.Timestamp v -> set(index, v);
    case java.util.Date v -> set(index, v);
    case byte[] v -> set(index, v);
    default -> set(index, value.toString());
    };
  }

  public CsvRecord set(int index, byte[] value) {
    return set(index, (value != null) ? BaseEncoder.BASE64.encode(value) : null);
  }

  public CsvRecord set(int index, Float value) {
    return set(index, (value != null) ? DecimalUtils.toPlainString(value) : null);
  }

  public CsvRecord set(int index, Double value) {
    return set(index, (value != null) ? DecimalUtils.toPlainString(value) : null);
  }

  public CsvRecord set(int index, BigDecimal value) {
    return set(index, (value != null) ? value.toPlainString() : null);
  }

  public CsvRecord set(int index, Enum<?> value) {
    return set(index, (value != null) ? value.name() : null);
  }

  public CsvRecord set(int index, java.sql.Date value) {
    return set(index, (value != null) ? value.toLocalDate().toString() : null);
  }

  public CsvRecord set(int index, java.sql.Time value) {
    return set(index, (value != null) ? value.toLocalTime().toString() : null);
  }

  public CsvRecord set(int index, java.sql.Timestamp value) {
    return set(index, (value != null) ? value.toLocalDateTime().toString() : null);
  }

  public CsvRecord set(int index, java.util.Date value) {
    return set(index, (value != null) ? value.toInstant().toString() : null);
  }

  @Override
  public String toString() {
    return Arrays.stream(values).map(v -> CsvProcessor.INSTANCE.escape(v)).collect(Collectors.joining(","));
  }
}
