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
import java.time.temporal.TemporalAccessor;
import java.time.temporal.TemporalAmount;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Function;

import com.appslandia.common.utils.Arguments;
import com.appslandia.common.utils.ObjectUtils;
import com.appslandia.common.utils.ParseUtils;
import com.appslandia.common.utils.STR;

/**
 * @author Loc Ha
 */
public class ValueMap extends MapWrapper<String, Object> {
  private static final long serialVersionUID = 1L;

  public ValueMap() {
    super(new LinkedHashMap<>());
  }

  public ValueMap(Map<String, Object> backingMap) throws IllegalArgumentException {
    super(backingMap);
    validateMap(backingMap);
  }

  public ValueMap set(String key, Object value) throws IllegalArgumentException {
    Arguments.notNull(key);
    validateValue(value);
    super.put(key, value);
    return this;
  }

  // Object

  public Object getReq(String key) throws IllegalStateException {
    var value = this.map.get(key);
    if (value == null) {
      throw failedGet("getReq", key);
    }
    return value;
  }

  private static IllegalStateException failedGet(String method, String key) {
    return new IllegalStateException(STR.fmt("Failed to {}('{}')", method, key));
  }

  private static IllegalStateException failedGet(String method, String key, Exception cause) {
    return new IllegalStateException(STR.fmt("Failed to {}('{}')", method, key), cause);
  }

  // ValueMap

  public ValueMap getValueMapReq(String key) throws IllegalStateException {
    var converted = doGetValueMap(key, "getValueMapReq");
    if (converted == null) {
      throw failedGet("getValueMapReq", key);
    }
    return converted;
  }

  public ValueMap getValueMap(String key) throws IllegalStateException {
    return doGetValueMap(key, "getValueMap");
  }

  public ValueMap getValueMap(String key, ValueMap ifNullOrInvalid) {
    try {
      var converted = getValueMap(key);
      return (converted != null) ? converted : ifNullOrInvalid;
    } catch (IllegalStateException ex) {
      return ifNullOrInvalid;
    }
  }

  @SuppressWarnings("unchecked")
  private ValueMap doGetValueMap(String key, String method) throws IllegalStateException {
    var value = this.map.get(key);
    if (value == null) {
      return null;
    }
    if (value instanceof ValueMap valueMap) {
      return valueMap;
    }
    if (value instanceof Map<?, ?> map) {
      try {
        return new ValueMap((Map<String, Object>) map);
      } catch (IllegalArgumentException ex) {
        throw failedGet(method, key, ex);
      }
    }
    throw failedGet(method, key);
  }

  // String

  public String getStringReq(String key) throws IllegalStateException {
    var value = this.map.get(key);
    if (value instanceof String str) {
      return str;
    }
    throw failedGet("getStringReq", key);
  }

  public String getString(String key) throws IllegalStateException {
    var value = this.map.get(key);
    if (value == null) {
      return null;
    }
    if (value instanceof String str) {
      return str;
    }
    throw failedGet("getString", key);
  }

  public String getString(String key, String ifNullOrInvalid) {
    var value = this.map.get(key);
    return (value instanceof String str) ? str : ifNullOrInvalid;
  }

  // Boolean

  public boolean getBool(String key) throws IllegalStateException {
    var converted = doGetBool(key, "getBool");
    if (converted == null) {
      throw failedGet("getBool", key);
    }
    return converted;
  }

  public boolean getBool(String key, boolean ifNullOrInvalid) {
    return getBoolOpt(key, ifNullOrInvalid);
  }

  public Boolean getBoolOpt(String key) throws IllegalStateException {
    return doGetBool(key, "getBoolOpt");
  }

  public Boolean getBoolOpt(String key, Boolean ifNullOrInvalid) {
    var value = this.map.get(key);
    if (value == null) {
      return ifNullOrInvalid;
    }
    var converted = toBool(value);
    return (converted != null) ? converted : ifNullOrInvalid;
  }

  private Boolean doGetBool(String key, String method) throws IllegalStateException {
    var value = this.map.get(key);
    if (value == null) {
      return null;
    }
    var converted = toBool(value);
    if (converted == null) {
      throw failedGet(method, key);
    }
    return converted;
  }

  // Byte

  public byte getByte(String key) throws IllegalStateException {
    var converted = doGetByte(key, "getByte");
    if (converted == null) {
      throw failedGet("getByte", key);
    }
    return converted;
  }

  public byte getByte(String key, byte ifNullOrInvalid) {
    return getByteOpt(key, ifNullOrInvalid);
  }

  public Byte getByteOpt(String key) throws IllegalStateException {
    return doGetByte(key, "getByteOpt");
  }

  public Byte getByteOpt(String key, Byte ifNullOrInvalid) {
    var value = this.map.get(key);
    if (value == null) {
      return ifNullOrInvalid;
    }
    try {
      var converted = toByte(value);
      return (converted != null) ? converted : ifNullOrInvalid;
    } catch (ArithmeticException ex) {
      return ifNullOrInvalid;
    }
  }

  private Byte doGetByte(String key, String method) throws IllegalStateException {
    var value = this.map.get(key);
    if (value == null) {
      return null;
    }
    try {
      var converted = toByte(value);
      if (converted == null) {
        throw failedGet(method, key);
      }
      return converted;
    } catch (ArithmeticException ex) {
      throw failedGet(method, key, ex);
    }
  }

  // Byte Array

  public byte[] getBytesReq(String key) throws IllegalStateException {
    var converted = doGetBytes(key, "getBytesReq");
    if (converted == null) {
      throw failedGet("getBytesReq", key);
    }
    return converted;
  }

  public byte[] getBytes(String key) throws IllegalStateException {
    return doGetBytes(key, "getBytes");
  }

  public byte[] getBytes(String key, byte[] ifNullOrInvalid) {
    var value = this.map.get(key);
    if (value == null) {
      return ifNullOrInvalid;
    }
    try {
      var converted = toBytes(value);
      return (converted != null) ? converted : ifNullOrInvalid;
    } catch (ArithmeticException ex) {
      return ifNullOrInvalid;
    }
  }

  private byte[] doGetBytes(String key, String method) throws IllegalStateException {
    var value = this.map.get(key);
    if (value == null) {
      return null;
    }
    try {
      var converted = toBytes(value);
      if (converted == null) {
        throw failedGet(method, key);
      }
      return converted;
    } catch (ArithmeticException ex) {
      throw failedGet(method, key, ex);
    }
  }

  // Short

  public short getShort(String key) throws IllegalStateException {
    var converted = doGetShort(key, "getShort");
    if (converted == null) {
      throw failedGet("getShort", key);
    }
    return converted;
  }

  public short getShort(String key, short ifNullOrInvalid) {
    return getShortOpt(key, ifNullOrInvalid);
  }

  public Short getShortOpt(String key) throws IllegalStateException {
    return doGetShort(key, "getShortOpt");
  }

  public Short getShortOpt(String key, Short ifNullOrInvalid) {
    var value = this.map.get(key);
    if (value == null) {
      return ifNullOrInvalid;
    }
    try {
      var converted = toShort(value);
      return (converted != null) ? converted : ifNullOrInvalid;
    } catch (ArithmeticException ex) {
      return ifNullOrInvalid;
    }
  }

  private Short doGetShort(String key, String method) throws IllegalStateException {
    var value = this.map.get(key);
    if (value == null) {
      return null;
    }
    try {
      var converted = toShort(value);
      if (converted == null) {
        throw failedGet(method, key);
      }
      return converted;
    } catch (ArithmeticException ex) {
      throw failedGet(method, key, ex);
    }
  }

  // Integer

  public int getInt(String key) throws IllegalStateException {
    var converted = doGetInt(key, "getInt");
    if (converted == null) {
      throw failedGet("getInt", key);
    }
    return converted;
  }

  public int getInt(String key, int ifNullOrInvalid) {
    return getIntOpt(key, ifNullOrInvalid);
  }

  public Integer getIntOpt(String key) throws IllegalStateException {
    return doGetInt(key, "getIntOpt");
  }

  public Integer getIntOpt(String key, Integer ifNullOrInvalid) {
    var value = this.map.get(key);
    if (value == null) {
      return ifNullOrInvalid;
    }
    try {
      var converted = toInt(value);
      return (converted != null) ? converted : ifNullOrInvalid;
    } catch (ArithmeticException ex) {
      return ifNullOrInvalid;
    }
  }

  private Integer doGetInt(String key, String method) throws IllegalStateException {
    var value = this.map.get(key);
    if (value == null) {
      return null;
    }
    try {
      var converted = toInt(value);
      if (converted == null) {
        throw failedGet(method, key);
      }
      return converted;
    } catch (ArithmeticException ex) {
      throw failedGet(method, key, ex);
    }
  }

  // Long

  public long getLong(String key) throws IllegalStateException {
    var converted = doGetLong(key, "getLong");
    if (converted == null) {
      throw failedGet("getLong", key);
    }
    return converted;
  }

  public long getLong(String key, long ifNullOrInvalid) {
    return getLongOpt(key, ifNullOrInvalid);
  }

  public Long getLongOpt(String key) throws IllegalStateException {
    return doGetLong(key, "getLongOpt");
  }

  public Long getLongOpt(String key, Long ifNullOrInvalid) {
    var value = this.map.get(key);
    if (value == null) {
      return ifNullOrInvalid;
    }
    try {
      var converted = toLong(value);
      return (converted != null) ? converted : ifNullOrInvalid;
    } catch (ArithmeticException ex) {
      return ifNullOrInvalid;
    }
  }

  private Long doGetLong(String key, String method) throws IllegalStateException {
    var value = this.map.get(key);
    if (value == null) {
      return null;
    }
    try {
      var converted = toLong(value);
      if (converted == null) {
        throw failedGet(method, key);
      }
      return converted;
    } catch (ArithmeticException ex) {
      throw failedGet(method, key, ex);
    }
  }

  // Float

  public float getFloat(String key) throws IllegalStateException {
    var converted = doGetFloat(key, "getFloat");
    if (converted == null) {
      throw failedGet("getFloat", key);
    }
    return converted;
  }

  public float getFloat(String key, float ifNullOrInvalid) {
    return getFloatOpt(key, ifNullOrInvalid);
  }

  public Float getFloatOpt(String key) throws IllegalStateException {
    return doGetFloat(key, "getFloatOpt");
  }

  public Float getFloatOpt(String key, Float ifNullOrInvalid) {
    var value = this.map.get(key);
    if (value == null) {
      return ifNullOrInvalid;
    }
    var converted = toFloat(value);
    return (converted != null) ? converted : ifNullOrInvalid;
  }

  private Float doGetFloat(String key, String method) throws IllegalStateException {
    var value = this.map.get(key);
    if (value == null) {
      return null;
    }
    var converted = toFloat(value);
    if (converted == null) {
      throw failedGet(method, key);
    }
    return converted;
  }

  // Double

  public double getDouble(String key) throws IllegalStateException {
    var converted = doGetDouble(key, "getDouble");
    if (converted == null) {
      throw failedGet("getDouble", key);
    }
    return converted;
  }

  public double getDouble(String key, double ifNullOrInvalid) {
    return getDoubleOpt(key, ifNullOrInvalid);
  }

  public Double getDoubleOpt(String key) throws IllegalStateException {
    return doGetDouble(key, "getDoubleOpt");
  }

  public Double getDoubleOpt(String key, Double ifNullOrInvalid) {
    var value = this.map.get(key);
    if (value == null) {
      return ifNullOrInvalid;
    }
    var converted = toDouble(value);
    return (converted != null) ? converted : ifNullOrInvalid;
  }

  private Double doGetDouble(String key, String method) throws IllegalStateException {
    var value = this.map.get(key);
    if (value == null) {
      return null;
    }
    var converted = toDouble(value);
    if (converted == null) {
      throw failedGet(method, key);
    }
    return converted;
  }

  // BigDecimal

  public BigDecimal getDecimalReq(String key) throws IllegalStateException {
    var converted = doGetDecimal(key, "getDecimalReq");
    if (converted == null) {
      throw failedGet("getDecimalReq", key);
    }
    return converted;
  }

  public BigDecimal getDecimal(String key) throws IllegalStateException {
    return doGetDecimal(key, "getDecimal");
  }

  public BigDecimal getDecimal(String key, BigDecimal ifNullOrInvalid) {
    var value = this.map.get(key);
    if (value == null) {
      return ifNullOrInvalid;
    }
    try {
      var converted = toDecimal(value);
      return (converted != null) ? converted : ifNullOrInvalid;
    } catch (NumberFormatException ex) {
      return ifNullOrInvalid;
    }
  }

  private BigDecimal doGetDecimal(String key, String method) throws IllegalStateException {
    var value = this.map.get(key);
    if (value == null) {
      return null;
    }
    try {
      var converted = toDecimal(value);
      if (converted == null) {
        throw failedGet(method, key);
      }
      return converted;
    } catch (NumberFormatException ex) {
      throw failedGet(method, key, ex);
    }
  }

  // ENUM

  public <E extends Enum<E>> E getEnumReq(String key, Class<E> type) throws IllegalStateException {
    var converted = doGetEnum(key, type, "getEnumReq");
    if (converted == null) {
      throw failedGet("getEnumReq", key);
    }
    return converted;
  }

  public <E extends Enum<E>> E getEnum(String key, Class<E> type) throws IllegalStateException {
    return doGetEnum(key, type, "getEnum");
  }

  public <E extends Enum<E>> E getEnum(String key, Class<E> type, E ifNullOrInvalid) {
    Arguments.notNull(type);
    var value = this.map.get(key);
    if (type.isInstance(value)) {
      return type.cast(value);
    }
    if (value instanceof String str) {
      try {
        var converted = ParseUtils.parseEnum(str, type);
        return (converted != null) ? converted : ifNullOrInvalid;
      } catch (IllegalArgumentException ex) {
        return ifNullOrInvalid;
      }
    }
    return ifNullOrInvalid;
  }

  private <E extends Enum<E>> E doGetEnum(String key, Class<E> type, String method) throws IllegalStateException {
    Arguments.notNull(type);
    var value = this.map.get(key);
    if (value == null) {
      return null;
    }
    if (type.isInstance(value)) {
      return type.cast(value);
    }
    if (value instanceof String str) {
      try {
        var converted = ParseUtils.parseEnum(str, type);
        if (converted != null) {
          return converted;
        }
      } catch (IllegalArgumentException ex) {
        throw failedGet(method, key, ex);
      }
    }
    throw failedGet(method, key);
  }

  // UUID

  public UUID getUUIDReq(String key) throws IllegalStateException {
    var converted = doGetUUID(key, "getUUIDReq");
    if (converted == null) {
      throw failedGet("getUUIDReq", key);
    }
    return converted;
  }

  public UUID getUUID(String key) throws IllegalStateException {
    return doGetUUID(key, "getUUID");
  }

  public UUID getUUID(String key, UUID ifNullOrInvalid) {
    var value = this.map.get(key);
    if (value instanceof UUID uuid) {
      return uuid;
    }
    if (value instanceof String str) {
      try {
        return UUID.fromString(str);
      } catch (IllegalArgumentException ex) {
        return ifNullOrInvalid;
      }
    }
    return ifNullOrInvalid;
  }

  private UUID doGetUUID(String key, String method) throws IllegalStateException {
    var value = this.map.get(key);
    if (value == null) {
      return null;
    }
    if (value instanceof UUID uuid) {
      return uuid;
    }
    if (value instanceof String str) {
      try {
        return UUID.fromString(str);
      } catch (IllegalArgumentException ex) {
        throw failedGet(method, key, ex);
      }
    }
    throw failedGet(method, key);
  }

  // Conversion helpers

  private static Boolean toBool(Object value) {
    return switch (value) {
    case Boolean b -> b;
    default -> null;
    };
  }

  private static Byte toByte(Object value) {
    return switch (value) {
    case Byte b -> b;
    case Short s -> toByteExact(s.longValue());
    case Integer i -> toByteExact(i.longValue());
    case Long l -> toByteExact(l);
    case BigInteger bi -> bi.byteValueExact();
    case BigDecimal bd -> bd.byteValueExact();
    default -> null;
    };
  }

  private static byte toByteExact(long value) {
    if (value < Byte.MIN_VALUE || value > Byte.MAX_VALUE) {
      throw new ArithmeticException("Byte overflow");
    }
    return (byte) value;
  }

  private static byte[] toBytes(Object value) {
    if (value instanceof byte[] bytes) {
      return bytes;
    }
    if (value instanceof List<?> list) {
      var bytes = new byte[list.size()];
      var index = 0;

      for (var element : list) {
        if (element == null) {
          return null;
        }
        var converted = toByte(element);
        if (converted == null) {
          return null;
        }
        bytes[index++] = converted;
      }
      return bytes;
    }
    return null;
  }

  private static Short toShort(Object value) {
    return switch (value) {
    case Byte b -> b.shortValue();
    case Short s -> s;
    case Integer i -> toShortExact(i.longValue());
    case Long l -> toShortExact(l);
    case BigInteger bi -> bi.shortValueExact();
    case BigDecimal bd -> bd.shortValueExact();
    default -> null;
    };
  }

  private static short toShortExact(long value) {
    if (value < Short.MIN_VALUE || value > Short.MAX_VALUE) {
      throw new ArithmeticException("Short overflow");
    }
    return (short) value;
  }

  private static Integer toInt(Object value) {
    return switch (value) {
    case Byte b -> b.intValue();
    case Short s -> s.intValue();
    case Integer i -> i;
    case Long l -> Math.toIntExact(l);
    case BigInteger bi -> bi.intValueExact();
    case BigDecimal bd -> bd.intValueExact();
    default -> null;
    };
  }

  private static Long toLong(Object value) {
    return switch (value) {
    case Byte b -> b.longValue();
    case Short s -> s.longValue();
    case Integer i -> i.longValue();
    case Long l -> l;
    case BigInteger bi -> bi.longValueExact();
    case BigDecimal bd -> bd.longValueExact();
    default -> null;
    };
  }

  private static Float toFloat(Object value) {
    return switch (value) {
    case Byte b -> b.floatValue();
    case Short s -> s.floatValue();
    case Integer i -> i.floatValue();
    case Long l -> l.floatValue();
    case Float f -> f.floatValue();
    case Double d -> d.floatValue();
    case BigInteger bi -> bi.floatValue();
    case BigDecimal bd -> bd.floatValue();
    default -> null;
    };
  }

  private static Double toDouble(Object value) {
    return switch (value) {
    case Byte b -> b.doubleValue();
    case Short s -> s.doubleValue();
    case Integer i -> i.doubleValue();
    case Long l -> l.doubleValue();
    case Float f -> f.doubleValue();
    case Double d -> d.doubleValue();
    case BigInteger bi -> bi.doubleValue();
    case BigDecimal bd -> bd.doubleValue();
    default -> null;
    };
  }

  private static BigDecimal toDecimal(Object value) {
    return switch (value) {
    case Byte b -> BigDecimal.valueOf(b.longValue());
    case Short s -> BigDecimal.valueOf(s.longValue());
    case Integer i -> BigDecimal.valueOf(i.longValue());
    case Long l -> BigDecimal.valueOf(l);
    case Float f -> new BigDecimal(Float.toString(f));
    case Double d -> BigDecimal.valueOf(d);
    case BigInteger bi -> new BigDecimal(bi);
    case BigDecimal bd -> bd;
    default -> null;
    };
  }

  // LocalDate

  public LocalDate getLocalDateReq(String key) throws IllegalStateException {
    var converted = doGetTemporal(key, "getLocalDateReq", LocalDate.class, ParseUtils::parseLocalDate);
    if (converted == null) {
      throw failedGet("getLocalDateReq", key);
    }
    return converted;
  }

  public LocalDate getLocalDate(String key) throws IllegalStateException {
    return doGetTemporal(key, "getLocalDate", LocalDate.class, ParseUtils::parseLocalDate);
  }

  public LocalDate getLocalDate(String key, LocalDate ifNullOrInvalid) {
    var value = this.map.get(key);
    if (value instanceof LocalDate typed) {
      return typed;
    }
    if (value instanceof String str) {
      return ParseUtils.parseLocalDate(str, ifNullOrInvalid);
    }
    return ifNullOrInvalid;
  }

  // LocalTime

  public LocalTime getLocalTimeReq(String key) throws IllegalStateException {
    var converted = doGetTemporal(key, "getLocalTimeReq", LocalTime.class, ParseUtils::parseLocalTime);
    if (converted == null) {
      throw failedGet("getLocalTimeReq", key);
    }
    return converted;
  }

  public LocalTime getLocalTime(String key) throws IllegalStateException {
    return doGetTemporal(key, "getLocalTime", LocalTime.class, ParseUtils::parseLocalTime);
  }

  public LocalTime getLocalTime(String key, LocalTime ifNullOrInvalid) {
    var value = this.map.get(key);
    if (value instanceof LocalTime typed) {
      return typed;
    }
    if (value instanceof String str) {
      return ParseUtils.parseLocalTime(str, ifNullOrInvalid);
    }
    return ifNullOrInvalid;
  }

  // LocalDateTime

  public LocalDateTime getLocalDateTimeReq(String key) throws IllegalStateException {
    var converted = doGetTemporal(key, "getLocalDateTimeReq", LocalDateTime.class, ParseUtils::parseLocalDateTime);
    if (converted == null) {
      throw failedGet("getLocalDateTimeReq", key);
    }
    return converted;
  }

  public LocalDateTime getLocalDateTime(String key) throws IllegalStateException {
    return doGetTemporal(key, "getLocalDateTime", LocalDateTime.class, ParseUtils::parseLocalDateTime);
  }

  public LocalDateTime getLocalDateTime(String key, LocalDateTime ifNullOrInvalid) {
    var value = this.map.get(key);
    if (value instanceof LocalDateTime typed) {
      return typed;
    }
    if (value instanceof String str) {
      return ParseUtils.parseLocalDateTime(str, ifNullOrInvalid);
    }
    return ifNullOrInvalid;
  }

  // OffsetTime

  public OffsetTime getOffsetTimeReq(String key) throws IllegalStateException {
    var converted = doGetTemporal(key, "getOffsetTimeReq", OffsetTime.class, ParseUtils::parseOffsetTime);
    if (converted == null) {
      throw failedGet("getOffsetTimeReq", key);
    }
    return converted;
  }

  public OffsetTime getOffsetTime(String key) throws IllegalStateException {
    return doGetTemporal(key, "getOffsetTime", OffsetTime.class, ParseUtils::parseOffsetTime);
  }

  public OffsetTime getOffsetTime(String key, OffsetTime ifNullOrInvalid) {
    var value = this.map.get(key);
    if (value instanceof OffsetTime typed) {
      return typed;
    }
    if (value instanceof String str) {
      return ParseUtils.parseOffsetTime(str, ifNullOrInvalid);
    }
    return ifNullOrInvalid;
  }

  // OffsetDateTime

  public OffsetDateTime getOffsetDateTimeReq(String key) throws IllegalStateException {
    var converted = doGetTemporal(key, "getOffsetDateTimeReq", OffsetDateTime.class, ParseUtils::parseOffsetDateTime);
    if (converted == null) {
      throw failedGet("getOffsetDateTimeReq", key);
    }
    return converted;
  }

  public OffsetDateTime getOffsetDateTime(String key) throws IllegalStateException {
    return doGetTemporal(key, "getOffsetDateTime", OffsetDateTime.class, ParseUtils::parseOffsetDateTime);
  }

  public OffsetDateTime getOffsetDateTime(String key, OffsetDateTime ifNullOrInvalid) {
    var value = this.map.get(key);
    if (value instanceof OffsetDateTime typed) {
      return typed;
    }
    if (value instanceof String str) {
      return ParseUtils.parseOffsetDateTime(str, ifNullOrInvalid);
    }
    return ifNullOrInvalid;
  }

  // YearMonth

  public YearMonth getYearMonthReq(String key) throws IllegalStateException {
    var converted = doGetTemporal(key, "getYearMonthReq", YearMonth.class, YearMonth::parse);
    if (converted == null) {
      throw failedGet("getYearMonthReq", key);
    }
    return converted;
  }

  public YearMonth getYearMonth(String key) throws IllegalStateException {
    return doGetTemporal(key, "getYearMonth", YearMonth.class, YearMonth::parse);
  }

  public YearMonth getYearMonth(String key, YearMonth ifNullOrInvalid) {
    var value = this.map.get(key);
    if (value instanceof YearMonth typed) {
      return typed;
    }
    if (value instanceof String str) {
      return ParseUtils.parseYearMonth(str, ifNullOrInvalid);
    }
    return ifNullOrInvalid;
  }

  // Instant

  public Instant getInstantReq(String key) throws IllegalStateException {
    var converted = doGetTemporal(key, "getInstantReq", Instant.class, Instant::parse);
    if (converted == null) {
      throw failedGet("getInstantReq", key);
    }
    return converted;
  }

  public Instant getInstant(String key) throws IllegalStateException {
    return doGetTemporal(key, "getInstant", Instant.class, Instant::parse);
  }

  public Instant getInstant(String key, Instant ifNullOrInvalid) {
    var value = this.map.get(key);
    if (value instanceof Instant typed) {
      return typed;
    }
    if (value instanceof String str) {
      return ParseUtils.parseInstant(str, ifNullOrInvalid);
    }
    return ifNullOrInvalid;
  }

  // Duration

  public Duration getDurationReq(String key) throws IllegalStateException {
    var converted = doGetTemporal(key, "getDurationReq", Duration.class, Duration::parse);
    if (converted == null) {
      throw failedGet("getDurationReq", key);
    }
    return converted;
  }

  public Duration getDuration(String key) throws IllegalStateException {
    return doGetTemporal(key, "getDuration", Duration.class, Duration::parse);
  }

  public Duration getDuration(String key, Duration ifNullOrInvalid) {
    var value = this.map.get(key);
    if (value instanceof Duration typed) {
      return typed;
    }
    if (value instanceof String str) {
      return ParseUtils.parseDuration(str, ifNullOrInvalid);
    }
    return ifNullOrInvalid;
  }

  private <T> T doGetTemporal(String key, String method, Class<T> type, Function<String, T> parser)
      throws IllegalStateException {
    var value = this.map.get(key);
    if (value == null) {
      return null;
    }
    if (type.isInstance(value)) {
      return type.cast(value);
    }
    if (value instanceof String str) {
      try {
        var converted = parser.apply(str);
        if (converted != null) {
          return converted;
        }
      } catch (DateTimeParseException ex) {
        throw failedGet(method, key, ex);
      }
    }
    throw failedGet(method, key);
  }

  protected void validateValue(Object value) throws IllegalArgumentException {
    if ((value == null) || isBasicValue(value)) {
      return;
    }
    if (value instanceof List) {
      validateList((List<?>) value);
      return;
    }
    if (value instanceof Map) {
      validateMap((Map<?, ?>) value);
      return;
    }
    throw new IllegalArgumentException("Unsupported value type: " + value.getClass());
  }

  protected boolean isBasicValue(Object value) {
    return value instanceof String || value instanceof Number || value instanceof Boolean
        || value instanceof TemporalAccessor || value instanceof TemporalAmount || value instanceof Enum<?>
        || value instanceof UUID || value instanceof byte[];
  }

  private void validateMap(Map<?, ?> map) throws IllegalArgumentException {
    if (map instanceof ValueMap) {
      return;
    }
    map.forEach((key, value) -> {
      Arguments.isTrue(key instanceof String, "Unsupported map key type: " + ObjectUtils.getClass(key));
      validateValue(value);
    });
  }

  private void validateList(List<?> list) throws IllegalArgumentException {
    list.forEach(value -> {
      validateValue(value);
    });
  }

  @Override
  public Object putIfAbsent(String key, Object value) throws IllegalArgumentException {
    Arguments.notNull(key);
    validateValue(value);
    return super.putIfAbsent(key, value);
  }

  @Override
  public Object put(String key, Object value) throws IllegalArgumentException {
    Arguments.notNull(key);
    validateValue(value);
    return super.put(key, value);
  }

  @Override
  public void putAll(Map<? extends String, ? extends Object> map) throws IllegalArgumentException {
    for (Entry<? extends String, ? extends Object> entry : map.entrySet()) {
      Arguments.notNull(entry.getKey());
      validateValue(entry.getValue());
    }
    for (Entry<? extends String, ? extends Object> entry : map.entrySet()) {
      super.put(entry.getKey(), entry.getValue());
    }
  }

  // UnsupportedOperationException

  @Unsupported
  @Override
  public Object compute(String key, BiFunction<? super String, ? super Object, ? extends Object> remappingFunction)
      throws UnsupportedOperationException {
    throw new UnsupportedOperationException();
  }

  @Unsupported
  @Override
  public Object computeIfAbsent(String key, Function<? super String, ? extends Object> mappingFunction)
      throws UnsupportedOperationException {
    throw new UnsupportedOperationException();
  }

  @Unsupported
  @Override
  public Object computeIfPresent(String key,
      BiFunction<? super String, ? super Object, ? extends Object> remappingFunction)
      throws UnsupportedOperationException {
    throw new UnsupportedOperationException();
  }

  @Unsupported
  @Override
  public Object merge(String key, Object value,
      BiFunction<? super Object, ? super Object, ? extends Object> remappingFunction)
      throws UnsupportedOperationException {
    throw new UnsupportedOperationException();
  }

  @Unsupported
  @Override
  public boolean replace(String key, Object oldValue, Object newValue) throws UnsupportedOperationException {
    throw new UnsupportedOperationException();
  }

  @Unsupported
  @Override
  public Object replace(String key, Object value) throws UnsupportedOperationException {
    throw new UnsupportedOperationException();
  }

  @Unsupported
  @Override
  public void replaceAll(BiFunction<? super String, ? super Object, ? extends Object> function)
      throws UnsupportedOperationException {
    throw new UnsupportedOperationException();
  }

  @Unsupported
  @Override
  public boolean remove(Object key, Object value) throws UnsupportedOperationException {
    throw new UnsupportedOperationException();
  }
}
