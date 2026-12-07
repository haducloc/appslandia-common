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
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.UUID;

import com.appslandia.common.base.CaseInsensitiveMap;
import com.appslandia.common.utils.STR;

/**
 *
 * @author Loc Ha
 *
 */
public class DataRecord extends CaseInsensitiveMap<Object> {
  private static final long serialVersionUID = 1L;

  public DataRecord() {
    super(new LinkedHashMap<>());
  }

  public DataRecord set(String columnLabel, Object value) {
    super.put(columnLabel, value);
    return this;
  }

  // Object

  public Object getReq(String columnLabel) throws IllegalStateException {
    var value = super.get(columnLabel);
    if (value == null) {
      throw failedGet("getReq", columnLabel);
    }
    return value;
  }

  // String

  public String getStringReq(String columnLabel) throws IllegalStateException {
    var converted = doGet(columnLabel, String.class, "getStringReq");
    if (converted == null) {
      throw failedGet("getStringReq", columnLabel);
    }
    return converted;
  }

  public String getString(String columnLabel) throws IllegalStateException {
    return doGet(columnLabel, String.class, "getString");
  }

  public String getString(String columnLabel, String ifNullOrInvalid) {
    return doGetOrDefault(columnLabel, String.class, ifNullOrInvalid);
  }

  // Boolean

  public boolean getBool(String columnLabel) throws IllegalStateException {
    var converted = doGet(columnLabel, Boolean.class, "getBool");
    if (converted == null) {
      throw failedGet("getBool", columnLabel);
    }
    return converted;
  }

  public boolean getBool(String columnLabel, boolean ifNullOrInvalid) {
    return getBoolOpt(columnLabel, Boolean.valueOf(ifNullOrInvalid));
  }

  public Boolean getBoolOpt(String columnLabel) throws IllegalStateException {
    return doGet(columnLabel, Boolean.class, "getBoolOpt");
  }

  public Boolean getBoolOpt(String columnLabel, Boolean ifNullOrInvalid) {
    return doGetOrDefault(columnLabel, Boolean.class, ifNullOrInvalid);
  }

  // Byte

  public byte getByte(String columnLabel) throws IllegalStateException {
    var converted = doGet(columnLabel, Byte.class, "getByte");
    if (converted == null) {
      throw failedGet("getByte", columnLabel);
    }
    return converted;
  }

  public byte getByte(String columnLabel, byte ifNullOrInvalid) {
    return getByteOpt(columnLabel, Byte.valueOf(ifNullOrInvalid));
  }

  public Byte getByteOpt(String columnLabel) throws IllegalStateException {
    return doGet(columnLabel, Byte.class, "getByteOpt");
  }

  public Byte getByteOpt(String columnLabel, Byte ifNullOrInvalid) {
    return doGetOrDefault(columnLabel, Byte.class, ifNullOrInvalid);
  }

  // Short

  public short getShort(String columnLabel) throws IllegalStateException {
    var converted = doGet(columnLabel, Short.class, "getShort");
    if (converted == null) {
      throw failedGet("getShort", columnLabel);
    }
    return converted;
  }

  public short getShort(String columnLabel, short ifNullOrInvalid) {
    return getShortOpt(columnLabel, Short.valueOf(ifNullOrInvalid));
  }

  public Short getShortOpt(String columnLabel) throws IllegalStateException {
    return doGet(columnLabel, Short.class, "getShortOpt");
  }

  public Short getShortOpt(String columnLabel, Short ifNullOrInvalid) {
    return doGetOrDefault(columnLabel, Short.class, ifNullOrInvalid);
  }

  // Integer

  public int getInt(String columnLabel) throws IllegalStateException {
    var converted = doGet(columnLabel, Integer.class, "getInt");
    if (converted == null) {
      throw failedGet("getInt", columnLabel);
    }
    return converted;
  }

  public int getInt(String columnLabel, int ifNullOrInvalid) {
    return getIntOpt(columnLabel, Integer.valueOf(ifNullOrInvalid));
  }

  public Integer getIntOpt(String columnLabel) throws IllegalStateException {
    return doGet(columnLabel, Integer.class, "getIntOpt");
  }

  public Integer getIntOpt(String columnLabel, Integer ifNullOrInvalid) {
    return doGetOrDefault(columnLabel, Integer.class, ifNullOrInvalid);
  }

  // Long

  public long getLong(String columnLabel) throws IllegalStateException {
    var converted = doGet(columnLabel, Long.class, "getLong");
    if (converted == null) {
      throw failedGet("getLong", columnLabel);
    }
    return converted;
  }

  public long getLong(String columnLabel, long ifNullOrInvalid) {
    return getLongOpt(columnLabel, Long.valueOf(ifNullOrInvalid));
  }

  public Long getLongOpt(String columnLabel) throws IllegalStateException {
    return doGet(columnLabel, Long.class, "getLongOpt");
  }

  public Long getLongOpt(String columnLabel, Long ifNullOrInvalid) {
    return doGetOrDefault(columnLabel, Long.class, ifNullOrInvalid);
  }

  // Float

  public float getFloat(String columnLabel) throws IllegalStateException {
    var converted = doGet(columnLabel, Float.class, "getFloat");
    if (converted == null) {
      throw failedGet("getFloat", columnLabel);
    }
    return converted;
  }

  public float getFloat(String columnLabel, float ifNullOrInvalid) {
    return getFloatOpt(columnLabel, Float.valueOf(ifNullOrInvalid));
  }

  public Float getFloatOpt(String columnLabel) throws IllegalStateException {
    return doGet(columnLabel, Float.class, "getFloatOpt");
  }

  public Float getFloatOpt(String columnLabel, Float ifNullOrInvalid) {
    return doGetOrDefault(columnLabel, Float.class, ifNullOrInvalid);
  }

  // Double

  public double getDouble(String columnLabel) throws IllegalStateException {
    var converted = doGet(columnLabel, Double.class, "getDouble");
    if (converted == null) {
      throw failedGet("getDouble", columnLabel);
    }
    return converted;
  }

  public double getDouble(String columnLabel, double ifNullOrInvalid) {
    return getDoubleOpt(columnLabel, Double.valueOf(ifNullOrInvalid));
  }

  public Double getDoubleOpt(String columnLabel) throws IllegalStateException {
    return doGet(columnLabel, Double.class, "getDoubleOpt");
  }

  public Double getDoubleOpt(String columnLabel, Double ifNullOrInvalid) {
    return doGetOrDefault(columnLabel, Double.class, ifNullOrInvalid);
  }

  // BigDecimal

  public BigDecimal getDecimalReq(String columnLabel) throws IllegalStateException {
    var converted = doGet(columnLabel, BigDecimal.class, "getDecimalReq");
    if (converted == null) {
      throw failedGet("getDecimalReq", columnLabel);
    }
    return converted;
  }

  public BigDecimal getDecimal(String columnLabel) throws IllegalStateException {
    return doGet(columnLabel, BigDecimal.class, "getDecimal");
  }

  public BigDecimal getDecimal(String columnLabel, BigDecimal ifNullOrInvalid) {
    return doGetOrDefault(columnLabel, BigDecimal.class, ifNullOrInvalid);
  }

  // Enum

  public <E extends Enum<E>> E getEnumReq(String columnLabel, Class<E> type) throws IllegalStateException {
    var converted = doGet(columnLabel, type, "getEnumReq");
    if (converted == null) {
      throw failedGet("getEnumReq", columnLabel);
    }
    return converted;
  }

  public <E extends Enum<E>> E getEnum(String columnLabel, Class<E> type) throws IllegalStateException {
    return doGet(columnLabel, type, "getEnum");
  }

  public <E extends Enum<E>> E getEnum(String columnLabel, Class<E> type, E ifNullOrInvalid) {
    return doGetOrDefault(columnLabel, type, ifNullOrInvalid);
  }

  // UUID

  public UUID getUUIDReq(String columnLabel) throws IllegalStateException {
    var converted = doGet(columnLabel, UUID.class, "getUUIDReq");
    if (converted == null) {
      throw failedGet("getUUIDReq", columnLabel);
    }
    return converted;
  }

  public UUID getUUID(String columnLabel) throws IllegalStateException {
    return doGet(columnLabel, UUID.class, "getUUID");
  }

  public UUID getUUID(String columnLabel, UUID ifNullOrInvalid) {
    return doGetOrDefault(columnLabel, UUID.class, ifNullOrInvalid);
  }

  // Bytes

  public byte[] getBytesReq(String columnLabel) throws IllegalStateException {
    var converted = doGet(columnLabel, byte[].class, "getBytesReq");
    if (converted == null) {
      throw failedGet("getBytesReq", columnLabel);
    }
    return converted;
  }

  public byte[] getBytes(String columnLabel) throws IllegalStateException {
    return doGet(columnLabel, byte[].class, "getBytes");
  }

  public byte[] getBytes(String columnLabel, byte[] ifNullOrInvalid) {
    return doGetOrDefault(columnLabel, byte[].class, ifNullOrInvalid);
  }

  // LocalDate

  public LocalDate getLocalDateReq(String columnLabel) throws IllegalStateException {
    var converted = doGet(columnLabel, LocalDate.class, "getLocalDateReq");
    if (converted == null) {
      throw failedGet("getLocalDateReq", columnLabel);
    }
    return converted;
  }

  public LocalDate getLocalDate(String columnLabel) throws IllegalStateException {
    return doGet(columnLabel, LocalDate.class, "getLocalDate");
  }

  public LocalDate getLocalDate(String columnLabel, LocalDate ifNullOrInvalid) {
    return doGetOrDefault(columnLabel, LocalDate.class, ifNullOrInvalid);
  }

  // LocalTime

  public LocalTime getLocalTimeReq(String columnLabel) throws IllegalStateException {
    var converted = doGet(columnLabel, LocalTime.class, "getLocalTimeReq");
    if (converted == null) {
      throw failedGet("getLocalTimeReq", columnLabel);
    }
    return converted;
  }

  public LocalTime getLocalTime(String columnLabel) throws IllegalStateException {
    return doGet(columnLabel, LocalTime.class, "getLocalTime");
  }

  public LocalTime getLocalTime(String columnLabel, LocalTime ifNullOrInvalid) {
    return doGetOrDefault(columnLabel, LocalTime.class, ifNullOrInvalid);
  }

  // LocalDateTime

  public LocalDateTime getLocalDateTimeReq(String columnLabel) throws IllegalStateException {
    var converted = doGet(columnLabel, LocalDateTime.class, "getLocalDateTimeReq");
    if (converted == null) {
      throw failedGet("getLocalDateTimeReq", columnLabel);
    }
    return converted;
  }

  public LocalDateTime getLocalDateTime(String columnLabel) throws IllegalStateException {
    return doGet(columnLabel, LocalDateTime.class, "getLocalDateTime");
  }

  public LocalDateTime getLocalDateTime(String columnLabel, LocalDateTime ifNullOrInvalid) {
    return doGetOrDefault(columnLabel, LocalDateTime.class, ifNullOrInvalid);
  }

  // YearMonth

  public YearMonth getYearMonthReq(String columnLabel) throws IllegalStateException {
    var converted = doGet(columnLabel, YearMonth.class, "getYearMonthReq");
    if (converted == null) {
      throw failedGet("getYearMonthReq", columnLabel);
    }
    return converted;
  }

  public YearMonth getYearMonth(String columnLabel) throws IllegalStateException {
    return doGet(columnLabel, YearMonth.class, "getYearMonth");
  }

  public YearMonth getYearMonth(String columnLabel, YearMonth ifNullOrInvalid) {
    return doGetOrDefault(columnLabel, YearMonth.class, ifNullOrInvalid);
  }

  // OffsetTime

  public OffsetTime getOffsetTimeReq(String columnLabel) throws IllegalStateException {
    var converted = doGet(columnLabel, OffsetTime.class, "getOffsetTimeReq");
    if (converted == null) {
      throw failedGet("getOffsetTimeReq", columnLabel);
    }
    return converted;
  }

  public OffsetTime getOffsetTime(String columnLabel) throws IllegalStateException {
    return doGet(columnLabel, OffsetTime.class, "getOffsetTime");
  }

  public OffsetTime getOffsetTime(String columnLabel, OffsetTime ifNullOrInvalid) {
    return doGetOrDefault(columnLabel, OffsetTime.class, ifNullOrInvalid);
  }

  // OffsetDateTime

  public OffsetDateTime getOffsetDateTimeReq(String columnLabel) throws IllegalStateException {
    var converted = doGet(columnLabel, OffsetDateTime.class, "getOffsetDateTimeReq");
    if (converted == null) {
      throw failedGet("getOffsetDateTimeReq", columnLabel);
    }
    return converted;
  }

  public OffsetDateTime getOffsetDateTime(String columnLabel) throws IllegalStateException {
    return doGet(columnLabel, OffsetDateTime.class, "getOffsetDateTime");
  }

  public OffsetDateTime getOffsetDateTime(String columnLabel, OffsetDateTime ifNullOrInvalid) {
    return doGetOrDefault(columnLabel, OffsetDateTime.class, ifNullOrInvalid);
  }

  // Instant

  public Instant getInstantReq(String columnLabel) throws IllegalStateException {
    var converted = doGet(columnLabel, Instant.class, "getInstantReq");
    if (converted == null) {
      throw failedGet("getInstantReq", columnLabel);
    }
    return converted;
  }

  public Instant getInstant(String columnLabel) throws IllegalStateException {
    return doGet(columnLabel, Instant.class, "getInstant");
  }

  public Instant getInstant(String columnLabel, Instant ifNullOrInvalid) {
    return doGetOrDefault(columnLabel, Instant.class, ifNullOrInvalid);
  }

  // Duration

  public Duration getDurationReq(String columnLabel) throws IllegalStateException {
    var converted = doGet(columnLabel, Duration.class, "getDurationReq");
    if (converted == null) {
      throw failedGet("getDurationReq", columnLabel);
    }
    return converted;
  }

  public Duration getDuration(String columnLabel) throws IllegalStateException {
    return doGet(columnLabel, Duration.class, "getDuration");
  }

  public Duration getDuration(String columnLabel, Duration ifNullOrInvalid) {
    return doGetOrDefault(columnLabel, Duration.class, ifNullOrInvalid);
  }

  // Shared typed getter helpers

  private <T> T doGet(String columnLabel, Class<T> type, String method) throws IllegalStateException {
    var value = super.get(columnLabel);
    if (value == null) {
      return null;
    }
    try {
      return type.cast(value);
    } catch (ClassCastException ex) {
      throw failedGet(method, columnLabel, ex);
    }
  }

  private <T> T doGetOrDefault(String columnLabel, Class<T> type, T ifNullOrInvalid) {
    var value = super.get(columnLabel);
    return type.isInstance(value) ? type.cast(value) : ifNullOrInvalid;
  }

  private static IllegalStateException failedGet(String method, String columnLabel) {
    return new IllegalStateException(STR.fmt("Failed to {}('{}')", method, columnLabel));
  }

  private static IllegalStateException failedGet(String method, String columnLabel, Exception cause) {
    return new IllegalStateException(STR.fmt("Failed to {}('{}')", method, columnLabel), cause);
  }

  // Values

  public Object[] toValues(Table table) {
    return toValues(table.getColumnLabels());
  }

  public Object[] toValues(String[] columnLabels) {
    return Arrays.stream(columnLabels).map(l -> super.get(l)).toArray();
  }
}
