// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.jdbc;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.OffsetTime;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 *
 * @author Loc Ha
 *
 */
@SuppressWarnings("resource")
public class ResultSetImplTest {

  @Test
  public void test_getBool() throws SQLException {
    var rs = new TestResultSet(new ResultSetColumn(1, "col1", Types.BOOLEAN)).set("col1", true);
    try (var impl = new ResultSetImpl(rs)) {

      Assertions.assertEquals(true, impl.getBoolean("col1"));
      Assertions.assertEquals(true, impl.getBoolean(1));
      Assertions.assertEquals(true, impl.getBool("col1", true));
      Assertions.assertEquals(Boolean.valueOf(true), impl.getBoolOpt("col1"));
      Assertions.assertEquals(Boolean.valueOf(true), impl.getBoolOpt("col1", true));
      Assertions.assertTrue(impl.getBool("col1"));

      // A real zero/false value is not SQL NULL.
      rs.set("col1", false);
      Assertions.assertEquals(false, impl.getBoolean("col1"));
      Assertions.assertEquals(false, impl.getBoolean(1));
      Assertions.assertEquals(false, impl.getBool("col1", true));
      Assertions.assertEquals(Boolean.valueOf(false), impl.getBoolOpt("col1"));
      Assertions.assertEquals(Boolean.valueOf(false), impl.getBoolOpt("col1", true));

      rs.set("col1", null);
      var ex = Assertions.assertThrows(IllegalStateException.class, () -> impl.getBoolean("col1"));
      Assertions.assertEquals("Failed to getBoolean('col1')", ex.getMessage());
      ex = Assertions.assertThrows(IllegalStateException.class, () -> impl.getBoolean(1));
      Assertions.assertEquals("Failed to getBoolean('1')", ex.getMessage());
      Assertions.assertEquals(true, impl.getBool("col1", true));
      Assertions.assertNull(impl.getBoolOpt("col1"));
      Assertions.assertEquals(Boolean.valueOf(true), impl.getBoolOpt("col1", true));
      Assertions.assertNull(impl.getBoolOpt("col1", null));
      ex = Assertions.assertThrows(IllegalStateException.class, () -> impl.getBool("col1"));
      Assertions.assertEquals("Failed to getBool('col1')", ex.getMessage());
    }
  }

  @Test
  public void test_getByte() throws SQLException {
    var rs = new TestResultSet(new ResultSetColumn(1, "col1", Types.TINYINT)).set("col1", (byte) 12);
    try (var impl = new ResultSetImpl(rs)) {

      Assertions.assertEquals((byte) 12, impl.getByte("col1"));
      Assertions.assertEquals((byte) 12, impl.getByte(1));
      Assertions.assertEquals((byte) 12, impl.getByte("col1", (byte) 7));
      Assertions.assertEquals(Byte.valueOf((byte) 12), impl.getByteOpt("col1"));
      Assertions.assertEquals(Byte.valueOf((byte) 12), impl.getByteOpt("col1", (byte) 7));

      // A real zero/false value is not SQL NULL.
      rs.set("col1", (byte) 0);
      Assertions.assertEquals((byte) 0, impl.getByte("col1"));
      Assertions.assertEquals((byte) 0, impl.getByte(1));
      Assertions.assertEquals((byte) 0, impl.getByte("col1", (byte) 7));
      Assertions.assertEquals(Byte.valueOf((byte) 0), impl.getByteOpt("col1"));
      Assertions.assertEquals(Byte.valueOf((byte) 0), impl.getByteOpt("col1", (byte) 7));

      rs.set("col1", null);
      var ex = Assertions.assertThrows(IllegalStateException.class, () -> impl.getByte("col1"));
      Assertions.assertEquals("Failed to getByte('col1')", ex.getMessage());
      ex = Assertions.assertThrows(IllegalStateException.class, () -> impl.getByte(1));
      Assertions.assertEquals("Failed to getByte('1')", ex.getMessage());
      Assertions.assertEquals((byte) 7, impl.getByte("col1", (byte) 7));
      Assertions.assertNull(impl.getByteOpt("col1"));
      Assertions.assertEquals(Byte.valueOf((byte) 7), impl.getByteOpt("col1", (byte) 7));
      Assertions.assertNull(impl.getByteOpt("col1", null));
    }
  }

  @Test
  public void test_getShort() throws SQLException {
    var rs = new TestResultSet(new ResultSetColumn(1, "col1", Types.SMALLINT)).set("col1", (short) 123);
    try (var impl = new ResultSetImpl(rs)) {

      Assertions.assertEquals((short) 123, impl.getShort("col1"));
      Assertions.assertEquals((short) 123, impl.getShort(1));
      Assertions.assertEquals((short) 123, impl.getShort("col1", (short) 7));
      Assertions.assertEquals(Short.valueOf((short) 123), impl.getShortOpt("col1"));
      Assertions.assertEquals(Short.valueOf((short) 123), impl.getShortOpt("col1", (short) 7));

      // A real zero/false value is not SQL NULL.
      rs.set("col1", (short) 0);
      Assertions.assertEquals((short) 0, impl.getShort("col1"));
      Assertions.assertEquals((short) 0, impl.getShort(1));
      Assertions.assertEquals((short) 0, impl.getShort("col1", (short) 7));
      Assertions.assertEquals(Short.valueOf((short) 0), impl.getShortOpt("col1"));
      Assertions.assertEquals(Short.valueOf((short) 0), impl.getShortOpt("col1", (short) 7));

      rs.set("col1", null);
      var ex = Assertions.assertThrows(IllegalStateException.class, () -> impl.getShort("col1"));
      Assertions.assertEquals("Failed to getShort('col1')", ex.getMessage());
      ex = Assertions.assertThrows(IllegalStateException.class, () -> impl.getShort(1));
      Assertions.assertEquals("Failed to getShort('1')", ex.getMessage());
      Assertions.assertEquals((short) 7, impl.getShort("col1", (short) 7));
      Assertions.assertNull(impl.getShortOpt("col1"));
      Assertions.assertEquals(Short.valueOf((short) 7), impl.getShortOpt("col1", (short) 7));
      Assertions.assertNull(impl.getShortOpt("col1", null));
    }
  }

  @Test
  public void test_getInt() throws SQLException {
    var rs = new TestResultSet(new ResultSetColumn(1, "col1", Types.INTEGER)).set("col1", 123);
    try (var impl = new ResultSetImpl(rs)) {

      Assertions.assertEquals(123, impl.getInt("col1"));
      Assertions.assertEquals(123, impl.getInt(1));
      Assertions.assertEquals(123, impl.getInt("col1", 7));
      Assertions.assertEquals(Integer.valueOf(123), impl.getIntOpt("col1"));
      Assertions.assertEquals(Integer.valueOf(123), impl.getIntOpt("col1", 7));

      // A real zero/false value is not SQL NULL.
      rs.set("col1", 0);
      Assertions.assertEquals(0, impl.getInt("col1"));
      Assertions.assertEquals(0, impl.getInt(1));
      Assertions.assertEquals(0, impl.getInt("col1", 7));
      Assertions.assertEquals(Integer.valueOf(0), impl.getIntOpt("col1"));
      Assertions.assertEquals(Integer.valueOf(0), impl.getIntOpt("col1", 7));

      rs.set("col1", null);
      var ex = Assertions.assertThrows(IllegalStateException.class, () -> impl.getInt("col1"));
      Assertions.assertEquals("Failed to getInt('col1')", ex.getMessage());
      ex = Assertions.assertThrows(IllegalStateException.class, () -> impl.getInt(1));
      Assertions.assertEquals("Failed to getInt('1')", ex.getMessage());
      Assertions.assertEquals(7, impl.getInt("col1", 7));
      Assertions.assertNull(impl.getIntOpt("col1"));
      Assertions.assertEquals(Integer.valueOf(7), impl.getIntOpt("col1", 7));
      Assertions.assertNull(impl.getIntOpt("col1", null));
    }
  }

  @Test
  public void test_getLong() throws SQLException {
    var rs = new TestResultSet(new ResultSetColumn(1, "col1", Types.BIGINT)).set("col1", 123L);
    try (var impl = new ResultSetImpl(rs)) {

      Assertions.assertEquals(123L, impl.getLong("col1"));
      Assertions.assertEquals(123L, impl.getLong(1));
      Assertions.assertEquals(123L, impl.getLong("col1", 7L));
      Assertions.assertEquals(Long.valueOf(123L), impl.getLongOpt("col1"));
      Assertions.assertEquals(Long.valueOf(123L), impl.getLongOpt("col1", 7L));

      // A real zero/false value is not SQL NULL.
      rs.set("col1", 0L);
      Assertions.assertEquals(0L, impl.getLong("col1"));
      Assertions.assertEquals(0L, impl.getLong(1));
      Assertions.assertEquals(0L, impl.getLong("col1", 7L));
      Assertions.assertEquals(Long.valueOf(0L), impl.getLongOpt("col1"));
      Assertions.assertEquals(Long.valueOf(0L), impl.getLongOpt("col1", 7L));

      rs.set("col1", null);
      var ex = Assertions.assertThrows(IllegalStateException.class, () -> impl.getLong("col1"));
      Assertions.assertEquals("Failed to getLong('col1')", ex.getMessage());
      ex = Assertions.assertThrows(IllegalStateException.class, () -> impl.getLong(1));
      Assertions.assertEquals("Failed to getLong('1')", ex.getMessage());
      Assertions.assertEquals(7L, impl.getLong("col1", 7L));
      Assertions.assertNull(impl.getLongOpt("col1"));
      Assertions.assertEquals(Long.valueOf(7L), impl.getLongOpt("col1", 7L));
      Assertions.assertNull(impl.getLongOpt("col1", null));
    }
  }

  @Test
  public void test_getFloat() throws SQLException {
    var rs = new TestResultSet(new ResultSetColumn(1, "col1", Types.REAL)).set("col1", 1.25f);
    try (var impl = new ResultSetImpl(rs)) {

      Assertions.assertEquals(1.25f, impl.getFloat("col1"));
      Assertions.assertEquals(1.25f, impl.getFloat(1));
      Assertions.assertEquals(1.25f, impl.getFloat("col1", 7f));
      Assertions.assertEquals(Float.valueOf(1.25f), impl.getFloatOpt("col1"));
      Assertions.assertEquals(Float.valueOf(1.25f), impl.getFloatOpt("col1", 7f));

      // A real zero/false value is not SQL NULL.
      rs.set("col1", 0f);
      Assertions.assertEquals(0f, impl.getFloat("col1"));
      Assertions.assertEquals(0f, impl.getFloat(1));
      Assertions.assertEquals(0f, impl.getFloat("col1", 7f));
      Assertions.assertEquals(Float.valueOf(0f), impl.getFloatOpt("col1"));
      Assertions.assertEquals(Float.valueOf(0f), impl.getFloatOpt("col1", 7f));

      rs.set("col1", null);
      var ex = Assertions.assertThrows(IllegalStateException.class, () -> impl.getFloat("col1"));
      Assertions.assertEquals("Failed to getFloat('col1')", ex.getMessage());
      ex = Assertions.assertThrows(IllegalStateException.class, () -> impl.getFloat(1));
      Assertions.assertEquals("Failed to getFloat('1')", ex.getMessage());
      Assertions.assertEquals(7f, impl.getFloat("col1", 7f));
      Assertions.assertNull(impl.getFloatOpt("col1"));
      Assertions.assertEquals(Float.valueOf(7f), impl.getFloatOpt("col1", 7f));
      Assertions.assertNull(impl.getFloatOpt("col1", null));
    }
  }

  @Test
  public void test_getDouble() throws SQLException {
    var rs = new TestResultSet(new ResultSetColumn(1, "col1", Types.DOUBLE)).set("col1", 1.25d);
    try (var impl = new ResultSetImpl(rs)) {

      Assertions.assertEquals(1.25d, impl.getDouble("col1"));
      Assertions.assertEquals(1.25d, impl.getDouble(1));
      Assertions.assertEquals(1.25d, impl.getDouble("col1", 7d));
      Assertions.assertEquals(Double.valueOf(1.25d), impl.getDoubleOpt("col1"));
      Assertions.assertEquals(Double.valueOf(1.25d), impl.getDoubleOpt("col1", 7d));

      // A real zero/false value is not SQL NULL.
      rs.set("col1", 0d);
      Assertions.assertEquals(0d, impl.getDouble("col1"));
      Assertions.assertEquals(0d, impl.getDouble(1));
      Assertions.assertEquals(0d, impl.getDouble("col1", 7d));
      Assertions.assertEquals(Double.valueOf(0d), impl.getDoubleOpt("col1"));
      Assertions.assertEquals(Double.valueOf(0d), impl.getDoubleOpt("col1", 7d));

      rs.set("col1", null);
      var ex = Assertions.assertThrows(IllegalStateException.class, () -> impl.getDouble("col1"));
      Assertions.assertEquals("Failed to getDouble('col1')", ex.getMessage());
      ex = Assertions.assertThrows(IllegalStateException.class, () -> impl.getDouble(1));
      Assertions.assertEquals("Failed to getDouble('1')", ex.getMessage());
      Assertions.assertEquals(7d, impl.getDouble("col1", 7d));
      Assertions.assertNull(impl.getDoubleOpt("col1"));
      Assertions.assertEquals(Double.valueOf(7d), impl.getDoubleOpt("col1", 7d));
      Assertions.assertNull(impl.getDoubleOpt("col1", null));
    }
  }

  @Test
  public void test_getString() throws SQLException {
    var value = "hello";
    var fallback = "default";
    var rs = new TestResultSet(new ResultSetColumn(1, "col1", Types.VARCHAR)).set("col1", value);
    try (var impl = new ResultSetImpl(rs)) {

      Assertions.assertEquals(value, impl.getStringReq("col1"));
      Assertions.assertEquals(value, impl.getString("col1"));
      Assertions.assertEquals(value, impl.getString("col1", fallback));
      rs.set(1, value);
      Assertions.assertEquals(value, impl.getString(1));
      Assertions.assertEquals(value, impl.getString("col1"));

      rs.set("col1", null);
      var ex = Assertions.assertThrows(IllegalStateException.class, () -> impl.getStringReq("col1"));
      Assertions.assertEquals("Failed to getStringReq('col1')", ex.getMessage());
      Assertions.assertNull(impl.getString("col1"));
      Assertions.assertEquals(fallback, impl.getString("col1", fallback));
      Assertions.assertNull(impl.getString("col1", null));
      rs.set(1, null);
      Assertions.assertNull(impl.getString(1));
      Assertions.assertNull(impl.getString("col1"));
    }
  }

  @Test
  public void test_getNString() throws SQLException {
    var value = "hello";
    var fallback = "default";
    var rs = new TestResultSet(new ResultSetColumn(1, "col1", Types.NVARCHAR)).set("col1", value);
    try (var impl = new ResultSetImpl(rs)) {

      Assertions.assertEquals(value, impl.getNStringReq("col1"));
      Assertions.assertEquals(value, impl.getNString("col1"));
      Assertions.assertEquals(value, impl.getNString("col1", fallback));
      rs.set(1, value);
      Assertions.assertEquals(value, impl.getNString(1));
      Assertions.assertEquals(value, impl.getNString("col1"));

      rs.set("col1", null);
      var ex = Assertions.assertThrows(IllegalStateException.class, () -> impl.getNStringReq("col1"));
      Assertions.assertEquals("Failed to getNStringReq('col1')", ex.getMessage());
      Assertions.assertNull(impl.getNString("col1"));
      Assertions.assertEquals(fallback, impl.getNString("col1", fallback));
      Assertions.assertNull(impl.getNString("col1", null));
      rs.set(1, null);
      Assertions.assertNull(impl.getNString(1));
      Assertions.assertNull(impl.getNString("col1"));
    }
  }

  @Test
  public void test_getDecimal() throws SQLException {
    var value = new BigDecimal("12.50");
    var fallback = BigDecimal.ZERO;
    var rs = new TestResultSet(new ResultSetColumn(1, "col1", Types.DECIMAL)).set("col1", value);
    try (var impl = new ResultSetImpl(rs)) {

      Assertions.assertEquals(value, impl.getDecimalReq("col1"));
      Assertions.assertEquals(value, impl.getDecimal("col1"));
      Assertions.assertEquals(value, impl.getDecimal("col1", fallback));
      rs.set(1, value);
      Assertions.assertEquals(value, impl.getBigDecimal(1));
      Assertions.assertEquals(value, impl.getBigDecimal("col1"));

      rs.set("col1", null);
      var ex = Assertions.assertThrows(IllegalStateException.class, () -> impl.getDecimalReq("col1"));
      Assertions.assertEquals("Failed to getDecimalReq('col1')", ex.getMessage());
      Assertions.assertNull(impl.getDecimal("col1"));
      Assertions.assertEquals(fallback, impl.getDecimal("col1", fallback));
      Assertions.assertNull(impl.getDecimal("col1", null));
      rs.set(1, null);
      Assertions.assertNull(impl.getBigDecimal(1));
      Assertions.assertNull(impl.getBigDecimal("col1"));
    }
  }

  @Test
  public void test_getLocalDate() throws SQLException {
    var value = LocalDate.of(2026, 11, 24);
    var fallback = LocalDate.of(2000, 1, 1);
    var rs = new TestResultSet(new ResultSetColumn(1, "col1", Types.DATE)).set("col1", value);
    try (var impl = new ResultSetImpl(rs)) {

      Assertions.assertEquals(value, impl.getLocalDateReq("col1"));
      Assertions.assertEquals(value, impl.getLocalDate("col1"));
      Assertions.assertEquals(value, impl.getLocalDate("col1", fallback));

      rs.set("col1", null);
      var ex = Assertions.assertThrows(IllegalStateException.class, () -> impl.getLocalDateReq("col1"));
      Assertions.assertEquals("Failed to getLocalDateReq('col1')", ex.getMessage());
      Assertions.assertNull(impl.getLocalDate("col1"));
      Assertions.assertEquals(fallback, impl.getLocalDate("col1", fallback));
      Assertions.assertNull(impl.getLocalDate("col1", null));
    }
  }

  @Test
  public void test_getLocalTime() throws SQLException {
    var value = LocalTime.of(12, 30);
    var fallback = LocalTime.MIDNIGHT;
    var rs = new TestResultSet(new ResultSetColumn(1, "col1", Types.TIME)).set("col1", value);
    try (var impl = new ResultSetImpl(rs)) {

      Assertions.assertEquals(value, impl.getLocalTimeReq("col1"));
      Assertions.assertEquals(value, impl.getLocalTime("col1"));
      Assertions.assertEquals(value, impl.getLocalTime("col1", fallback));

      rs.set("col1", null);
      var ex = Assertions.assertThrows(IllegalStateException.class, () -> impl.getLocalTimeReq("col1"));
      Assertions.assertEquals("Failed to getLocalTimeReq('col1')", ex.getMessage());
      Assertions.assertNull(impl.getLocalTime("col1"));
      Assertions.assertEquals(fallback, impl.getLocalTime("col1", fallback));
      Assertions.assertNull(impl.getLocalTime("col1", null));
    }
  }

  @Test
  public void test_getLocalDateTime() throws SQLException {
    var value = LocalDateTime.parse("2026-11-24T12:30:00");
    var fallback = LocalDateTime.parse("2000-01-01T00:00:00");
    var rs = new TestResultSet(new ResultSetColumn(1, "col1", Types.TIMESTAMP)).set("col1", value);
    try (var impl = new ResultSetImpl(rs)) {

      Assertions.assertEquals(value, impl.getLocalDateTimeReq("col1"));
      Assertions.assertEquals(value, impl.getLocalDateTime("col1"));
      Assertions.assertEquals(value, impl.getLocalDateTime("col1", fallback));

      rs.set("col1", null);
      var ex = Assertions.assertThrows(IllegalStateException.class, () -> impl.getLocalDateTimeReq("col1"));
      Assertions.assertEquals("Failed to getLocalDateTimeReq('col1')", ex.getMessage());
      Assertions.assertNull(impl.getLocalDateTime("col1"));
      Assertions.assertEquals(fallback, impl.getLocalDateTime("col1", fallback));
      Assertions.assertNull(impl.getLocalDateTime("col1", null));
    }
  }

  @Test
  public void test_getOffsetTime() throws SQLException {
    var value = OffsetTime.parse("12:30:00-06:00");
    var fallback = OffsetTime.parse("00:00:00Z");
    var rs = new TestResultSet(new ResultSetColumn(1, "col1", Types.TIME_WITH_TIMEZONE)).set("col1", value);
    try (var impl = new ResultSetImpl(rs)) {

      Assertions.assertEquals(value, impl.getOffsetTimeReq("col1"));
      Assertions.assertEquals(value, impl.getOffsetTime("col1"));
      Assertions.assertEquals(value, impl.getOffsetTime("col1", fallback));

      rs.set("col1", null);
      var ex = Assertions.assertThrows(IllegalStateException.class, () -> impl.getOffsetTimeReq("col1"));
      Assertions.assertEquals("Failed to getOffsetTimeReq('col1')", ex.getMessage());
      Assertions.assertNull(impl.getOffsetTime("col1"));
      Assertions.assertEquals(fallback, impl.getOffsetTime("col1", fallback));
      Assertions.assertNull(impl.getOffsetTime("col1", null));
    }
  }

  @Test
  public void test_getOffsetDateTime() throws SQLException {
    var value = OffsetDateTime.parse("2026-11-24T12:30:00-06:00");
    var fallback = OffsetDateTime.parse("2000-01-01T00:00:00Z");
    var rs = new TestResultSet(new ResultSetColumn(1, "col1", Types.TIMESTAMP_WITH_TIMEZONE)).set("col1", value);
    try (var impl = new ResultSetImpl(rs)) {

      Assertions.assertEquals(value, impl.getOffsetDateTimeReq("col1"));
      Assertions.assertEquals(value, impl.getOffsetDateTime("col1"));
      Assertions.assertEquals(value, impl.getOffsetDateTime("col1", fallback));

      rs.set("col1", null);
      var ex = Assertions.assertThrows(IllegalStateException.class, () -> impl.getOffsetDateTimeReq("col1"));
      Assertions.assertEquals("Failed to getOffsetDateTimeReq('col1')", ex.getMessage());
      Assertions.assertNull(impl.getOffsetDateTime("col1"));
      Assertions.assertEquals(fallback, impl.getOffsetDateTime("col1", fallback));
      Assertions.assertNull(impl.getOffsetDateTime("col1", null));
    }
  }

  @Test
  public void test_getBytes() throws SQLException {
    var value = new byte[] { 1, 2, 3 };
    var rs = new TestResultSet(new ResultSetColumn(1, "col1", Types.VARBINARY)).set("col1", value);
    try (var impl = new ResultSetImpl(rs)) {
      Assertions.assertArrayEquals(value, impl.getBytes("col1"));
      Assertions.assertArrayEquals(value, impl.getBytes(1));
      rs.set("col1", null);
      Assertions.assertNull(impl.getBytes("col1"));
      Assertions.assertNull(impl.getBytes(1));
    }
  }

  @Test
  public void test_getObject_sqlTypes() throws SQLException {
    var columns = List.of(new ResultSetColumn(1, "d", Types.DATE), new ResultSetColumn(2, "t", Types.TIME),
        new ResultSetColumn(3, "dt", Types.TIMESTAMP), new ResultSetColumn(4, "ot", Types.TIME_WITH_TIMEZONE),
        new ResultSetColumn(5, "odt", Types.TIMESTAMP_WITH_TIMEZONE), new ResultSetColumn(6, "n", Types.INTEGER));
    var rs = new TestResultSet(columns);
    try (var impl = new ResultSetImpl(rs)) {
      // Isolate SQL-type routing from JdbcUtils metadata extraction.
      impl.columns = columns;
      var v1 = LocalDate.of(2026, 11, 24);
      rs.set(1, v1);
      Assertions.assertEquals(v1, impl.getObject(1));
      Assertions.assertEquals(v1, impl.getObject("d"));
      rs.set(1, null);
      Assertions.assertNull(impl.getObject(1));
      Assertions.assertNull(impl.getObject("d"));

      var v2 = LocalTime.of(12, 30);
      rs.set(2, v2);
      Assertions.assertEquals(v2, impl.getObject(2));
      Assertions.assertEquals(v2, impl.getObject("t"));
      rs.set(2, null);
      Assertions.assertNull(impl.getObject(2));
      Assertions.assertNull(impl.getObject("t"));

      var v3 = LocalDateTime.parse("2026-11-24T12:30:00");
      rs.set(3, v3);
      Assertions.assertEquals(v3, impl.getObject(3));
      Assertions.assertEquals(v3, impl.getObject("dt"));
      rs.set(3, null);
      Assertions.assertNull(impl.getObject(3));
      Assertions.assertNull(impl.getObject("dt"));

      var v4 = OffsetTime.parse("12:30:00Z");
      rs.set(4, v4);
      Assertions.assertEquals(v4, impl.getObject(4));
      Assertions.assertEquals(v4, impl.getObject("ot"));
      rs.set(4, null);
      Assertions.assertNull(impl.getObject(4));
      Assertions.assertNull(impl.getObject("ot"));

      var v5 = OffsetDateTime.parse("2026-11-24T12:30:00Z");
      rs.set(5, v5);
      Assertions.assertEquals(v5, impl.getObject(5));
      Assertions.assertEquals(v5, impl.getObject("odt"));
      rs.set(5, null);
      Assertions.assertNull(impl.getObject(5));
      Assertions.assertNull(impl.getObject("odt"));

      var v6 = 123;
      rs.set(6, v6);
      Assertions.assertEquals(v6, impl.getObject(6));
      Assertions.assertEquals(v6, impl.getObject("n"));
      rs.set(6, null);
      Assertions.assertNull(impl.getObject(6));
      Assertions.assertNull(impl.getObject("n"));

      Assertions.assertEquals("Invalid column index: 0",
          Assertions.assertThrows(SQLException.class, () -> impl.getObject(0)).getMessage());
      Assertions.assertEquals("Invalid column index: 7",
          Assertions.assertThrows(SQLException.class, () -> impl.getObject(7)).getMessage());
    }
  }

  @Test
  public void test_getObject_typed() throws SQLException {
    var rs = new TestResultSet(new ResultSetColumn(1, "col1", Types.INTEGER)).set("col1", 123);
    try (var impl = new ResultSetImpl(rs)) {
      Assertions.assertEquals(Integer.valueOf(123), impl.getObject("col1", Integer.class));
      Assertions.assertEquals(Integer.valueOf(123), impl.getObject(1, Integer.class));
    }
  }

  @Test
  public void test_getter_sqlException() throws SQLException {
    var rs = new TestResultSet(new ResultSetColumn(1, "col1", Types.VARCHAR));
    try (var impl = new ResultSetImpl(rs)) {
      var ex = Assertions.assertThrows(SQLException.class, () -> impl.getInt("missing"));
      Assertions.assertEquals("Invalid column label: missing", ex.getMessage());
      Assertions.assertThrows(SQLException.class, () -> impl.getInt("missing", 7));
      Assertions.assertThrows(SQLException.class, () -> impl.getIntOpt("missing"));
      Assertions.assertThrows(SQLException.class, () -> impl.getIntOpt("missing", 7));
      rs.set("col1", "not a date");
      Assertions.assertThrows(SQLException.class, () -> impl.getLocalDateReq("col1"));
      Assertions.assertThrows(SQLException.class, () -> impl.getLocalDate("col1", LocalDate.MIN));
    }
  }

  @Test
  public void test_wasNull_tracks_last_getter() throws SQLException {
    var rs = new TestResultSet(new ResultSetColumn(1, "a", Types.INTEGER), new ResultSetColumn(2, "b", Types.INTEGER))
        .set("a", null).set("b", 0);
    try (var impl = new ResultSetImpl(rs)) {
      Assertions.assertNull(impl.getIntOpt("a"));
      Assertions.assertTrue(impl.wasNull());
      Assertions.assertEquals(0, impl.getInt("b", 7));
      Assertions.assertFalse(impl.wasNull());
      Assertions.assertNull(impl.getIntOpt("a"));
      Assertions.assertTrue(impl.wasNull());
    }
  }

  @Test
  public void test_close() throws SQLException {
    var rs = new TestResultSet(new ResultSetColumn(1, "col1", Types.JAVA_OBJECT));
    try (var impl = new ResultSetImpl(rs)) {
      Assertions.assertFalse(impl.isClosed());
      Assertions.assertFalse(rs.isClosed());
    }
    Assertions.assertTrue(rs.isClosed());
  }
}
