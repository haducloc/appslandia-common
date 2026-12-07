// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.jdbc;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import javax.sql.rowset.RowSetMetaDataImpl;

/**
 * Single-row, in-memory ResultSet for getter tests. The cursor starts on the row. Unsupported operations fail
 * explicitly rather than silently returning defaults.
 * 
 * @author Loc Ha
 *
 */
public final class TestResultSet implements ResultSet {
  private final List<ResultSetColumn> columns;
  private final Object[] values;
  private boolean lastWasNull;
  private boolean closed;

  public TestResultSet(ResultSetColumn... columns) {
    this(List.of(columns));
  }

  public TestResultSet(List<ResultSetColumn> columns) {
    if (columns.isEmpty()) {
      throw new IllegalArgumentException("At least one column is required.");
    }
    this.columns = List.copyOf(columns);
    this.values = new Object[columns.size()];
    for (int i = 0; i < columns.size(); i++) {
      if (columns.get(i).getIndex() != i + 1) {
        throw new IllegalArgumentException("Column indexes must be sequential and one-based.");
      }
    }
  }

  public TestResultSet set(int columnIndex, Object value) throws SQLException {
    checkIndex(columnIndex);
    values[columnIndex - 1] = value;
    return this;
  }

  public TestResultSet set(String columnLabel, Object value) throws SQLException {
    return set(findColumn(columnLabel), value);
  }

  private void checkOpen() throws SQLException {
    if (closed) {
      throw new SQLException("ResultSet is closed.");
    }
  }

  private void checkIndex(int columnIndex) throws SQLException {
    checkOpen();
    if (columnIndex < 1 || columnIndex > values.length) {
      throw new SQLException("Invalid column index: " + columnIndex);
    }
  }

  private Object read(int columnIndex) throws SQLException {
    checkIndex(columnIndex);
    var value = values[columnIndex - 1];
    lastWasNull = value == null;
    return value;
  }

  private <T> T read(int columnIndex, Class<T> type) throws SQLException {
    var value = read(columnIndex);
    if (value == null) {
      return null;
    }
    if (!type.isInstance(value)) {
      throw new SQLException("Unsupported conversion to " + type.getName());
    }
    return type.cast(value);
  }

  @Override
  public String getString(String columnLabel) throws java.sql.SQLException {
    return read(findColumn(columnLabel), String.class);
  }

  @Override
  public String getString(int columnIndex) throws java.sql.SQLException {
    return read(columnIndex, String.class);
  }

  @Override
  public String getNString(String columnLabel) throws java.sql.SQLException {
    return read(findColumn(columnLabel), String.class);
  }

  @Override
  public String getNString(int columnIndex) throws java.sql.SQLException {
    return read(columnIndex, String.class);
  }

  @Override
  public boolean getBoolean(int columnIndex) throws java.sql.SQLException {
    var value = read(columnIndex, Boolean.class);
    return (value != null) ? value : false;
  }

  @Override
  public boolean getBoolean(String columnLabel) throws java.sql.SQLException {
    var value = read(findColumn(columnLabel), Boolean.class);
    return (value != null) ? value : false;
  }

  @Override
  public byte getByte(String columnLabel) throws java.sql.SQLException {
    var value = read(findColumn(columnLabel), Byte.class);
    return (value != null) ? value : (byte) 0;
  }

  @Override
  public byte getByte(int columnIndex) throws java.sql.SQLException {
    var value = read(columnIndex, Byte.class);
    return (value != null) ? value : (byte) 0;
  }

  @Override
  public byte[] getBytes(int columnIndex) throws java.sql.SQLException {
    return read(columnIndex, byte[].class);
  }

  @Override
  public byte[] getBytes(String columnLabel) throws java.sql.SQLException {
    return read(findColumn(columnLabel), byte[].class);
  }

  @Override
  public short getShort(int columnIndex) throws java.sql.SQLException {
    var value = read(columnIndex, Short.class);
    return (value != null) ? value : (short) 0;
  }

  @Override
  public short getShort(String columnLabel) throws java.sql.SQLException {
    var value = read(findColumn(columnLabel), Short.class);
    return (value != null) ? value : (short) 0;
  }

  @Override
  public int getInt(int columnIndex) throws java.sql.SQLException {
    var value = read(columnIndex, Integer.class);
    return (value != null) ? value : 0;
  }

  @Override
  public int getInt(String columnLabel) throws java.sql.SQLException {
    var value = read(findColumn(columnLabel), Integer.class);
    return (value != null) ? value : 0;
  }

  @Override
  public long getLong(String columnLabel) throws java.sql.SQLException {
    var value = read(findColumn(columnLabel), Long.class);
    return (value != null) ? value : 0L;
  }

  @Override
  public long getLong(int columnIndex) throws java.sql.SQLException {
    var value = read(columnIndex, Long.class);
    return (value != null) ? value : 0L;
  }

  @Override
  public float getFloat(String columnLabel) throws java.sql.SQLException {
    var value = read(findColumn(columnLabel), Float.class);
    return (value != null) ? value : 0f;
  }

  @Override
  public float getFloat(int columnIndex) throws java.sql.SQLException {
    var value = read(columnIndex, Float.class);
    return (value != null) ? value : 0f;
  }

  @Override
  public double getDouble(String columnLabel) throws java.sql.SQLException {
    var value = read(findColumn(columnLabel), Double.class);
    return (value != null) ? value : 0d;
  }

  @Override
  public double getDouble(int columnIndex) throws java.sql.SQLException {
    var value = read(columnIndex, Double.class);
    return (value != null) ? value : 0d;
  }

  @Override
  @Deprecated
  public java.math.BigDecimal getBigDecimal(String columnLabel, int scale) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getBigDecimal");
  }

  @Override
  public java.math.BigDecimal getBigDecimal(String columnLabel) throws java.sql.SQLException {
    return read(findColumn(columnLabel), java.math.BigDecimal.class);
  }

  @Override
  @Deprecated
  public java.math.BigDecimal getBigDecimal(int columnIndex, int scale) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getBigDecimal");
  }

  @Override
  public java.math.BigDecimal getBigDecimal(int columnIndex) throws java.sql.SQLException {
    return read(columnIndex, java.math.BigDecimal.class);
  }

  @Override
  public java.sql.Date getDate(int columnIndex, java.util.Calendar cal) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getDate");
  }

  @Override
  public java.sql.Date getDate(String columnLabel) throws java.sql.SQLException {
    return java.sql.Date.class.cast(getObject(findColumn(columnLabel)));
  }

  @Override
  public java.sql.Date getDate(String columnLabel, java.util.Calendar cal) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getDate");
  }

  @Override
  public java.sql.Date getDate(int columnIndex) throws java.sql.SQLException {
    return java.sql.Date.class.cast(getObject(columnIndex));
  }

  @Override
  public java.sql.Time getTime(int columnIndex, java.util.Calendar cal) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getTime");
  }

  @Override
  public java.sql.Time getTime(String columnLabel, java.util.Calendar cal) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getTime");
  }

  @Override
  public java.sql.Time getTime(int columnIndex) throws java.sql.SQLException {
    return java.sql.Time.class.cast(getObject(columnIndex));
  }

  @Override
  public java.sql.Time getTime(String columnLabel) throws java.sql.SQLException {
    return java.sql.Time.class.cast(getObject(findColumn(columnLabel)));
  }

  @Override
  public java.sql.Timestamp getTimestamp(String columnLabel) throws java.sql.SQLException {
    return java.sql.Timestamp.class.cast(getObject(findColumn(columnLabel)));
  }

  @Override
  public java.sql.Timestamp getTimestamp(int columnIndex, java.util.Calendar cal) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getTimestamp");
  }

  @Override
  public java.sql.Timestamp getTimestamp(String columnLabel, java.util.Calendar cal) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getTimestamp");
  }

  @Override
  public java.sql.Timestamp getTimestamp(int columnIndex) throws java.sql.SQLException {
    return java.sql.Timestamp.class.cast(getObject(columnIndex));
  }

  @Override
  public Object getObject(int columnIndex, java.util.Map<String, Class<?>> map) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getObject");
  }

  @Override
  public Object getObject(String columnLabel) throws java.sql.SQLException {
    return getObject(findColumn(columnLabel));
  }

  @Override
  public Object getObject(int columnIndex) throws java.sql.SQLException {
    var value = read(columnIndex);
    // Untyped JDBC getters expose legacy SQL temporal types.
    if (value instanceof LocalDate date) {
      return java.sql.Date.valueOf(date);
    }
    if (value instanceof LocalTime time) {
      return java.sql.Time.valueOf(time);
    }
    if (value instanceof LocalDateTime dateTime) {
      return java.sql.Timestamp.valueOf(dateTime);
    }
    return value;
  }

  @Override
  public Object getObject(String columnLabel, java.util.Map<String, Class<?>> map) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getObject");
  }

  @Override
  public <T> T getObject(int columnIndex, Class<T> type) throws java.sql.SQLException {
    return read(columnIndex, type);
  }

  @Override
  public <T> T getObject(String columnLabel, Class<T> type) throws java.sql.SQLException {
    return read(findColumn(columnLabel), type);
  }

  @Override
  public java.net.URL getURL(String columnLabel) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getURL");
  }

  @Override
  public java.net.URL getURL(int columnIndex) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getURL");
  }

  @Override
  public java.sql.Array getArray(String columnLabel) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getArray");
  }

  @Override
  public java.sql.Array getArray(int columnIndex) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getArray");
  }

  @Override
  public java.sql.SQLXML getSQLXML(String columnLabel) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getSQLXML");
  }

  @Override
  public java.sql.SQLXML getSQLXML(int columnIndex) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getSQLXML");
  }

  @Override
  public java.sql.Ref getRef(int columnIndex) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getRef");
  }

  @Override
  public java.sql.Ref getRef(String columnLabel) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getRef");
  }

  @Override
  public java.sql.RowId getRowId(String columnLabel) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getRowId");
  }

  @Override
  public java.sql.RowId getRowId(int columnIndex) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getRowId");
  }

  @Override
  public java.sql.Clob getClob(int columnIndex) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getClob");
  }

  @Override
  public java.sql.Clob getClob(String columnLabel) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getClob");
  }

  @Override
  public java.sql.NClob getNClob(int columnIndex) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getNClob");
  }

  @Override
  public java.sql.NClob getNClob(String columnLabel) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getNClob");
  }

  @Override
  public java.io.InputStream getAsciiStream(String columnLabel) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getAsciiStream");
  }

  @Override
  public java.io.InputStream getAsciiStream(int columnIndex) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getAsciiStream");
  }

  @Override
  public java.io.Reader getCharacterStream(int columnIndex) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getCharacterStream");
  }

  @Override
  public java.io.Reader getCharacterStream(String columnLabel) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getCharacterStream");
  }

  @Override
  public java.io.Reader getNCharacterStream(int columnIndex) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getNCharacterStream");
  }

  @Override
  public java.io.Reader getNCharacterStream(String columnLabel) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getNCharacterStream");
  }

  @Override
  @Deprecated
  public java.io.InputStream getUnicodeStream(int columnIndex) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getUnicodeStream");
  }

  @Override
  @Deprecated
  public java.io.InputStream getUnicodeStream(String columnLabel) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getUnicodeStream");
  }

  @Override
  public java.sql.Blob getBlob(String columnLabel) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getBlob");
  }

  @Override
  public java.sql.Blob getBlob(int columnIndex) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getBlob");
  }

  @Override
  public java.io.InputStream getBinaryStream(String columnLabel) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getBinaryStream");
  }

  @Override
  public java.io.InputStream getBinaryStream(int columnIndex) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getBinaryStream");
  }

  @Override
  public int getConcurrency() throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getConcurrency");
  }

  @Override
  public String getCursorName() throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getCursorName");
  }

  @Override
  public int getFetchDirection() throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getFetchDirection");
  }

  @Override
  public int getFetchSize() throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getFetchSize");
  }

  @Override
  public int getHoldability() throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getHoldability");
  }

  @Override
  public java.sql.ResultSetMetaData getMetaData() throws java.sql.SQLException {
    checkOpen();
    var metadata = new RowSetMetaDataImpl();
    metadata.setColumnCount(columns.size());
    for (var column : columns) {
      metadata.setColumnName(column.getIndex(), column.getName());
      metadata.setColumnLabel(column.getIndex(), column.getName());
      metadata.setColumnType(column.getIndex(), column.getSqlType());
    }
    return metadata;
  }

  @Override
  public int getRow() throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getRow");
  }

  @Override
  public java.sql.Statement getStatement() throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getStatement");
  }

  @Override
  public int getType() throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getType");
  }

  @Override
  public java.sql.SQLWarning getWarnings() throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("getWarnings");
  }

  @Override
  public void updateBoolean(String columnLabel, boolean x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateBoolean");
  }

  @Override
  public void updateBoolean(int columnIndex, boolean x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateBoolean");
  }

  @Override
  public void updateString(int columnIndex, String x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateString");
  }

  @Override
  public void updateString(String columnLabel, String x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateString");
  }

  @Override
  public void updateNString(String columnLabel, String nString) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateNString");
  }

  @Override
  public void updateNString(int columnIndex, String nString) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateNString");
  }

  @Override
  public void updateBytes(String columnLabel, byte[] x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateBytes");
  }

  @Override
  public void updateBytes(int columnIndex, byte[] x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateBytes");
  }

  @Override
  public void updateByte(String columnLabel, byte x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateByte");
  }

  @Override
  public void updateByte(int columnIndex, byte x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateByte");
  }

  @Override
  public void updateShort(String columnLabel, short x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateShort");
  }

  @Override
  public void updateShort(int columnIndex, short x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateShort");
  }

  @Override
  public void updateInt(int columnIndex, int x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateInt");
  }

  @Override
  public void updateInt(String columnLabel, int x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateInt");
  }

  @Override
  public void updateLong(String columnLabel, long x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateLong");
  }

  @Override
  public void updateLong(int columnIndex, long x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateLong");
  }

  @Override
  public void updateFloat(String columnLabel, float x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateFloat");
  }

  @Override
  public void updateFloat(int columnIndex, float x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateFloat");
  }

  @Override
  public void updateDouble(String columnLabel, double x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateDouble");
  }

  @Override
  public void updateDouble(int columnIndex, double x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateDouble");
  }

  @Override
  public void updateBigDecimal(int columnIndex, java.math.BigDecimal x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateBigDecimal");
  }

  @Override
  public void updateBigDecimal(String columnLabel, java.math.BigDecimal x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateBigDecimal");
  }

  @Override
  public void updateAsciiStream(String columnLabel, java.io.InputStream x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateAsciiStream");
  }

  @Override
  public void updateAsciiStream(int columnIndex, java.io.InputStream x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateAsciiStream");
  }

  @Override
  public void updateAsciiStream(String columnLabel, java.io.InputStream x, int length) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateAsciiStream");
  }

  @Override
  public void updateAsciiStream(String columnLabel, java.io.InputStream x, long length) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateAsciiStream");
  }

  @Override
  public void updateAsciiStream(int columnIndex, java.io.InputStream x, int length) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateAsciiStream");
  }

  @Override
  public void updateAsciiStream(int columnIndex, java.io.InputStream x, long length) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateAsciiStream");
  }

  @Override
  public void updateBinaryStream(String columnLabel, java.io.InputStream x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateBinaryStream");
  }

  @Override
  public void updateBinaryStream(String columnLabel, java.io.InputStream x, int length) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateBinaryStream");
  }

  @Override
  public void updateBinaryStream(String columnLabel, java.io.InputStream x, long length) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateBinaryStream");
  }

  @Override
  public void updateBinaryStream(int columnIndex, java.io.InputStream x, long length) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateBinaryStream");
  }

  @Override
  public void updateBinaryStream(int columnIndex, java.io.InputStream x, int length) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateBinaryStream");
  }

  @Override
  public void updateBinaryStream(int columnIndex, java.io.InputStream x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateBinaryStream");
  }

  @Override
  public void updateCharacterStream(int columnIndex, java.io.Reader x, long length) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateCharacterStream");
  }

  @Override
  public void updateCharacterStream(String columnLabel, java.io.Reader reader, long length)
      throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateCharacterStream");
  }

  @Override
  public void updateCharacterStream(int columnIndex, java.io.Reader x, int length) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateCharacterStream");
  }

  @Override
  public void updateCharacterStream(int columnIndex, java.io.Reader x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateCharacterStream");
  }

  @Override
  public void updateCharacterStream(String columnLabel, java.io.Reader reader, int length)
      throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateCharacterStream");
  }

  @Override
  public void updateCharacterStream(String columnLabel, java.io.Reader reader) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateCharacterStream");
  }

  @Override
  public void updateNull(int columnIndex) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateNull");
  }

  @Override
  public void updateNull(String columnLabel) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateNull");
  }

  @Override
  public void updateDate(int columnIndex, java.sql.Date x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateDate");
  }

  @Override
  public void updateDate(String columnLabel, java.sql.Date x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateDate");
  }

  @Override
  public void updateTime(String columnLabel, java.sql.Time x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateTime");
  }

  @Override
  public void updateTime(int columnIndex, java.sql.Time x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateTime");
  }

  @Override
  public void updateTimestamp(String columnLabel, java.sql.Timestamp x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateTimestamp");
  }

  @Override
  public void updateTimestamp(int columnIndex, java.sql.Timestamp x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateTimestamp");
  }

  @Override
  public void updateObject(int columnIndex, Object x, java.sql.SQLType targetSqlType, int scaleOrLength)
      throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateObject");
  }

  @Override
  public void updateObject(int columnIndex, Object x, java.sql.SQLType targetSqlType) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateObject");
  }

  @Override
  public void updateObject(String columnLabel, Object x, java.sql.SQLType targetSqlType, int scaleOrLength)
      throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateObject");
  }

  @Override
  public void updateObject(String columnLabel, Object x, java.sql.SQLType targetSqlType) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateObject");
  }

  @Override
  public void updateObject(String columnLabel, Object x, int scaleOrLength) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateObject");
  }

  @Override
  public void updateObject(int columnIndex, Object x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateObject");
  }

  @Override
  public void updateObject(int columnIndex, Object x, int scaleOrLength) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateObject");
  }

  @Override
  public void updateObject(String columnLabel, Object x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateObject");
  }

  @Override
  public void updateRow() throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateRow");
  }

  @Override
  public void updateRef(int columnIndex, java.sql.Ref x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateRef");
  }

  @Override
  public void updateRef(String columnLabel, java.sql.Ref x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateRef");
  }

  @Override
  public void updateBlob(String columnLabel, java.io.InputStream inputStream, long length)
      throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateBlob");
  }

  @Override
  public void updateBlob(String columnLabel, java.io.InputStream inputStream) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateBlob");
  }

  @Override
  public void updateBlob(int columnIndex, java.io.InputStream inputStream) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateBlob");
  }

  @Override
  public void updateBlob(int columnIndex, java.io.InputStream inputStream, long length) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateBlob");
  }

  @Override
  public void updateBlob(String columnLabel, java.sql.Blob x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateBlob");
  }

  @Override
  public void updateBlob(int columnIndex, java.sql.Blob x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateBlob");
  }

  @Override
  public void updateClob(String columnLabel, java.sql.Clob x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateClob");
  }

  @Override
  public void updateClob(int columnIndex, java.sql.Clob x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateClob");
  }

  @Override
  public void updateClob(int columnIndex, java.io.Reader reader, long length) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateClob");
  }

  @Override
  public void updateClob(int columnIndex, java.io.Reader reader) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateClob");
  }

  @Override
  public void updateClob(String columnLabel, java.io.Reader reader) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateClob");
  }

  @Override
  public void updateClob(String columnLabel, java.io.Reader reader, long length) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateClob");
  }

  @Override
  public void updateArray(int columnIndex, java.sql.Array x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateArray");
  }

  @Override
  public void updateArray(String columnLabel, java.sql.Array x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateArray");
  }

  @Override
  public void updateRowId(int columnIndex, java.sql.RowId x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateRowId");
  }

  @Override
  public void updateRowId(String columnLabel, java.sql.RowId x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateRowId");
  }

  @Override
  public void updateNClob(String columnLabel, java.io.Reader reader) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateNClob");
  }

  @Override
  public void updateNClob(int columnIndex, java.io.Reader reader) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateNClob");
  }

  @Override
  public void updateNClob(int columnIndex, java.sql.NClob nClob) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateNClob");
  }

  @Override
  public void updateNClob(String columnLabel, java.io.Reader reader, long length) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateNClob");
  }

  @Override
  public void updateNClob(String columnLabel, java.sql.NClob nClob) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateNClob");
  }

  @Override
  public void updateNClob(int columnIndex, java.io.Reader reader, long length) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateNClob");
  }

  @Override
  public void updateSQLXML(String columnLabel, java.sql.SQLXML xmlObject) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateSQLXML");
  }

  @Override
  public void updateSQLXML(int columnIndex, java.sql.SQLXML xmlObject) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateSQLXML");
  }

  @Override
  public void updateNCharacterStream(int columnIndex, java.io.Reader x) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateNCharacterStream");
  }

  @Override
  public void updateNCharacterStream(String columnLabel, java.io.Reader reader) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateNCharacterStream");
  }

  @Override
  public void updateNCharacterStream(String columnLabel, java.io.Reader reader, long length)
      throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateNCharacterStream");
  }

  @Override
  public void updateNCharacterStream(int columnIndex, java.io.Reader x, long length) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("updateNCharacterStream");
  }

  @Override
  public boolean rowUpdated() throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("rowUpdated");
  }

  @Override
  public void cancelRowUpdates() throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("cancelRowUpdates");
  }

  @Override
  public boolean wasNull() throws java.sql.SQLException {
    checkOpen();
    return lastWasNull;
  }

  @Override
  public boolean isBeforeFirst() throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("isBeforeFirst");
  }

  @Override
  public void beforeFirst() throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("beforeFirst");
  }

  @Override
  public void refreshRow() throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("refreshRow");
  }

  @Override
  public boolean absolute(int row) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("absolute");
  }

  @Override
  public void afterLast() throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("afterLast");
  }

  @Override
  public void clearWarnings() throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("clearWarnings");
  }

  @Override
  public void deleteRow() throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("deleteRow");
  }

  @Override
  public int findColumn(String columnLabel) throws java.sql.SQLException {
    checkOpen();
    for (var column : columns) {
      if (column.getName().equalsIgnoreCase(columnLabel)) {
        return column.getIndex();
      }
    }
    throw new SQLException("Invalid column label: " + columnLabel);
  }

  @Override
  public boolean first() throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("first");
  }

  @Override
  public void insertRow() throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("insertRow");
  }

  @Override
  public boolean isAfterLast() throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("isAfterLast");
  }

  @Override
  public boolean isClosed() throws java.sql.SQLException {
    return closed;
  }

  @Override
  public boolean isFirst() throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("isFirst");
  }

  @Override
  public boolean isLast() throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("isLast");
  }

  @Override
  public boolean last() throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("last");
  }

  @Override
  public void moveToCurrentRow() throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("moveToCurrentRow");
  }

  @Override
  public void moveToInsertRow() throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("moveToInsertRow");
  }

  @Override
  public boolean next() throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("next");
  }

  @Override
  public boolean previous() throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("previous");
  }

  @Override
  public boolean relative(int rows) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("relative");
  }

  @Override
  public boolean rowDeleted() throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("rowDeleted");
  }

  @Override
  public boolean rowInserted() throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("rowInserted");
  }

  @Override
  public void setFetchDirection(int direction) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("setFetchDirection");
  }

  @Override
  public void setFetchSize(int rows) throws java.sql.SQLException {
    throw new SQLFeatureNotSupportedException("setFetchSize");
  }

  @Override
  public boolean isWrapperFor(Class<?> iface) throws java.sql.SQLException {
    return iface.isInstance(this);
  }

  @Override
  public <T> T unwrap(Class<T> iface) throws java.sql.SQLException {
    if (iface.isInstance(this)) {
      return iface.cast(this);
    }
    throw new SQLException("Not a wrapper for " + iface.getName());
  }

  @Override
  public void close() throws java.sql.SQLException {
    closed = true;
  }
}
