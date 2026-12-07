// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.jdbc;

import java.io.OutputStream;
import java.io.Writer;
import java.sql.BatchUpdateException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.appslandia.common.base.DangerTaskConfirm;
import com.appslandia.common.utils.Asserts;

/**
 *
 * @author Loc Ha
 *
 */
public class DbContext implements AutoCloseable {

  protected final ConnectionImpl conn;

  protected final Map<String, PreparedStatementImpl> stats = new LinkedHashMap<>();
  protected final Set<String> bQueries = new LinkedHashSet<>();

  /**
   * Constructs a DbContext using the current SQL connection provided by
   * {@link com.appslandia.common.jdbc.ConnectionImpl#getCurrent()} as the underlying connection.
   *
   */
  public DbContext() throws java.sql.SQLException {
    this(ConnectionImpl.getCurrent());
  }

  /**
   * Constructs a DbContext using an external connection.
   * <p>
   * The connection must have autoCommit enabled. DbContext temporarily takes control of the transaction by disabling
   * autoCommit. When DbContext is closed, any uncommitted work is rolled back and autoCommit is restored to true.
   * DbContext does not close the connection.
   *
   * @param conn The external connection.
   */
  public DbContext(ConnectionImpl conn) throws java.sql.SQLException {
    this.conn = Asserts.notNull(conn);
    Asserts.isTrue(conn.getAutoCommit(), "Connection must have autoCommit enabled before creating DbContext.");

    conn.setAutoCommit(false);
  }

  // Update Utilities

  public int executeUpdate(String sql) throws java.sql.SQLException {
    return conn.executeUpdate(sql);
  }

  public int executeUpdate(String pQuery, Object... params) throws java.sql.SQLException {
    return executeUpdate(pQuery, params, false);
  }

  public int executeUpdate(String pQuery, Map<String, Object> params) throws java.sql.SQLException {
    return executeUpdate(pQuery, params, false);
  }

  public int executeUpdateBatch(String pQuery, Object... params) throws java.sql.SQLException {
    return executeUpdate(pQuery, params, true);
  }

  public int executeUpdateBatch(String pQuery, Map<String, Object> params) throws java.sql.SQLException {
    return executeUpdate(pQuery, params, true);
  }

  private int executeUpdate(String pQuery, Object[] params, boolean addBatch) throws java.sql.SQLException {
    return executeUpdate(pQuery, JdbcUtils.toParameters(params), addBatch);
  }

  private int executeUpdate(String pQuery, Map<String, Object> params, boolean addBatch) throws java.sql.SQLException {
    var stat = prepareStatement(pQuery, params, addBatch);

    if (!addBatch) {
      return stat.executeUpdate();
    }

    addBatch(stat, pQuery);
    return -1;
  }

  // Execute Utilities

  public <K, V> Map<K, V> executeMap(String sql, ResultSetMapper<K> keyMapper, ResultSetMapper<V> valueMapper)
      throws java.sql.SQLException {
    return executeMap(sql, keyMapper, valueMapper, new HashMap<>());
  }

  public <K, V> Map<K, V> executeMap(String sql, ResultSetMapper<K> keyMapper, ResultSetMapper<V> valueMapper,
      Map<K, V> map) throws java.sql.SQLException {
    return conn.executeMap(sql, keyMapper, valueMapper, map);
  }

  public <K, V> Map<K, V> executeMap(String pQuery, Object[] params, ResultSetMapper<K> keyMapper,
      ResultSetMapper<V> valueMapper) throws java.sql.SQLException {
    return executeMap(pQuery, params, keyMapper, valueMapper, new HashMap<>());
  }

  public <K, V> Map<K, V> executeMap(String pQuery, Object[] params, ResultSetMapper<K> keyMapper,
      ResultSetMapper<V> valueMapper, Map<K, V> map) throws java.sql.SQLException {
    return executeMap(pQuery, JdbcUtils.toParameters(params), keyMapper, valueMapper, map);
  }

  public <K, V> Map<K, V> executeMap(String pQuery, Map<String, Object> params, ResultSetMapper<K> keyMapper,
      ResultSetMapper<V> valueMapper) throws java.sql.SQLException {
    return executeMap(pQuery, params, keyMapper, valueMapper, new HashMap<>());
  }

  public <K, V> Map<K, V> executeMap(String pQuery, Map<String, Object> params, ResultSetMapper<K> keyMapper,
      ResultSetMapper<V> valueMapper, Map<K, V> map) throws java.sql.SQLException {
    var stat = prepareStatement(pQuery, params);

    try (var rs = stat.executeQuery()) {
      return JdbcUtils.executeMap(rs, keyMapper, valueMapper, map);
    }
  }

  public <V> Set<V> executeSet(String sql, ResultSetMapper<V> valueMapper) throws java.sql.SQLException {
    return executeSet(sql, valueMapper, new HashSet<>());
  }

  public <V> Set<V> executeSet(String sql, ResultSetMapper<V> valueMapper, Set<V> set) throws java.sql.SQLException {
    return conn.executeSet(sql, valueMapper, set);
  }

  public <V> Set<V> executeSet(String pQuery, Object[] params, ResultSetMapper<V> valueMapper)
      throws java.sql.SQLException {
    return executeSet(pQuery, params, valueMapper, new HashSet<>());
  }

  public <V> Set<V> executeSet(String pQuery, Object[] params, ResultSetMapper<V> valueMapper, Set<V> set)
      throws java.sql.SQLException {
    return executeSet(pQuery, JdbcUtils.toParameters(params), valueMapper, set);
  }

  public <V> Set<V> executeSet(String pQuery, Map<String, Object> params, ResultSetMapper<V> valueMapper)
      throws java.sql.SQLException {
    return executeSet(pQuery, params, valueMapper, new HashSet<>());
  }

  public <V> Set<V> executeSet(String pQuery, Map<String, Object> params, ResultSetMapper<V> valueMapper, Set<V> set)
      throws java.sql.SQLException {
    var stat = prepareStatement(pQuery, params);

    try (var rs = stat.executeQuery()) {
      return JdbcUtils.executeSet(rs, valueMapper, set);
    }
  }

  public <T> List<T> executeList(String sql, ResultSetMapper<T> mapper) throws java.sql.SQLException {
    return executeList(sql, mapper, new ArrayList<>());
  }

  public <T> List<T> executeList(String sql, ResultSetMapper<T> mapper, List<T> list) throws java.sql.SQLException {
    return conn.executeList(sql, mapper, list);
  }

  public <T> List<T> executeList(String pQuery, Object[] params, ResultSetMapper<T> mapper)
      throws java.sql.SQLException {
    return executeList(pQuery, params, mapper, new ArrayList<>());
  }

  public <T> List<T> executeList(String pQuery, Object[] params, ResultSetMapper<T> mapper, List<T> list)
      throws java.sql.SQLException {
    return executeList(pQuery, JdbcUtils.toParameters(params), mapper, list);
  }

  public <T> List<T> executeList(String pQuery, Map<String, Object> params, ResultSetMapper<T> mapper)
      throws java.sql.SQLException {
    return executeList(pQuery, params, mapper, new ArrayList<>());
  }

  public <T> List<T> executeList(String pQuery, Map<String, Object> params, ResultSetMapper<T> mapper, List<T> list)
      throws java.sql.SQLException {
    var stat = prepareStatement(pQuery, params);

    try (var rs = stat.executeQuery()) {
      return JdbcUtils.executeList(rs, mapper, list);
    }
  }

  public <T> T executeSingle(String sql, ResultSetMapper<T> mapper) throws java.sql.SQLException {
    return conn.executeSingle(sql, mapper);
  }

  public <T> T executeSingle(String pQuery, Object[] params, ResultSetMapper<T> mapper) throws java.sql.SQLException {
    return executeSingle(pQuery, JdbcUtils.toParameters(params), mapper);
  }

  public <T> T executeSingle(String pQuery, Map<String, Object> params, ResultSetMapper<T> mapper)
      throws java.sql.SQLException {
    var stat = prepareStatement(pQuery, params);

    try (var rs = stat.executeQuery()) {
      return JdbcUtils.executeSingle(rs, mapper);
    }
  }

  public long executeCount(String sql) throws java.sql.SQLException {
    return executeScalar(sql, Long.class);
  }

  public long executeCount(String pQuery, Object... params) throws java.sql.SQLException {
    return executeScalar(pQuery, params, Long.class);
  }

  public long executeCount(String pQuery, Map<String, Object> params) throws java.sql.SQLException {
    return executeScalar(pQuery, params, Long.class);
  }

  public <T> T executeScalar(String sql, Class<T> type) throws java.sql.SQLException {
    return conn.executeScalar(sql, type);
  }

  public <T> T executeScalar(String pQuery, Object[] params, Class<T> type) throws java.sql.SQLException {
    return executeScalar(pQuery, JdbcUtils.toParameters(params), type);
  }

  public <T> T executeScalar(String pQuery, Map<String, Object> params, Class<T> type) throws java.sql.SQLException {
    var stat = prepareStatement(pQuery, params);

    try (ResultSet rs = stat.executeQuery()) {
      return JdbcUtils.executeScalar(rs, type);
    }
  }

  public void executeQuery(String sql, ResultSetHandler handler) throws Exception {
    conn.executeQuery(sql, handler);
  }

  public void executeQuery(String pQuery, Object[] params, ResultSetHandler handler) throws Exception {
    executeQuery(pQuery, JdbcUtils.toParameters(params), handler);
  }

  public void executeQuery(String pQuery, Map<String, Object> params, ResultSetHandler handler) throws Exception {
    var stat = prepareStatement(pQuery, params);

    try (var rs = stat.executeQuery()) {
      while (rs.next()) {
        handler.handle(rs);
      }
    }
  }

  public void executeStream(String sql, String streamLabel, OutputStream out, ResultSetHandler handler)
      throws Exception {
    conn.executeStream(sql, streamLabel, out, handler);
  }

  public void executeStream(String pQuery, Object[] params, String streamLabel, OutputStream out,
      ResultSetHandler handler) throws Exception {
    executeStream(pQuery, JdbcUtils.toParameters(params), streamLabel, out, handler);
  }

  public void executeStream(String pQuery, Map<String, Object> params, String streamLabel, OutputStream out,
      ResultSetHandler handler) throws Exception {
    var stat = prepareStatement(pQuery, params);

    try (var rs = stat.executeQuery()) {
      JdbcUtils.executeStream(rs, streamLabel, out, handler);
    }
  }

  public void executeStream(String sql, String streamLabel, Writer out, ResultSetHandler handler) throws Exception {
    conn.executeStream(sql, streamLabel, out, handler);
  }

  public void executeStream(String pQuery, Object[] params, String streamLabel, Writer out, ResultSetHandler handler)
      throws Exception {
    executeStream(pQuery, JdbcUtils.toParameters(params), streamLabel, out, handler);
  }

  public void executeStream(String pQuery, Map<String, Object> params, String streamLabel, Writer out,
      ResultSetHandler handler) throws Exception {
    var stat = prepareStatement(pQuery, params);

    try (var rs = stat.executeQuery()) {
      JdbcUtils.executeStream(rs, streamLabel, out, handler);
    }
  }

  public void executeNStream(String sql, String streamLabel, Writer out, ResultSetHandler handler) throws Exception {
    conn.executeNStream(sql, streamLabel, out, handler);
  }

  public void executeNStream(String pQuery, Object[] params, String streamLabel, Writer out, ResultSetHandler handler)
      throws Exception {
    executeNStream(pQuery, JdbcUtils.toParameters(params), streamLabel, out, handler);
  }

  public void executeNStream(String pQuery, Map<String, Object> params, String streamLabel, Writer out,
      ResultSetHandler handler) throws Exception {
    var stat = prepareStatement(pQuery, params);

    try (var rs = stat.executeQuery()) {
      JdbcUtils.executeNStream(rs, streamLabel, out, handler);
    }
  }

  public void dropTables(DangerTaskConfirm taskConfirm, String... tableNames) throws java.sql.SQLException {
    conn.dropTables(taskConfirm, tableNames);
  }

  public void backupTables(String... tableNames) throws java.sql.SQLException {
    conn.backupTables(tableNames);
  }

  public int backupTable(String originalTable, String backupTable) throws java.sql.SQLException {
    return conn.backupTable(originalTable, backupTable);
  }

  public void truncTables(DangerTaskConfirm taskConfirm, String... tableNames) throws java.sql.SQLException {
    conn.truncTables(taskConfirm, tableNames);
  }

  public void resetIdentity(String... tableNames) throws java.sql.SQLException {
    conn.resetIdentity(tableNames);
  }

  public String getTableNames(boolean tablePkIdentityOnly) throws java.sql.SQLException {
    return conn.getTableNames(tablePkIdentityOnly);
  }

  public String getTableNames(String hasColumnName) throws java.sql.SQLException {
    return conn.getTableNames(hasColumnName);
  }

  public String getColumnNames(String tableName) throws java.sql.SQLException {
    return conn.getColumnNames(tableName);
  }

  public String getDistinctValues(String tableName, String columnLabel) throws java.sql.SQLException {
    return conn.getDistinctValues(tableName, columnLabel);
  }

  // Batch

  public void executeBatch() throws java.sql.SQLException {
    assertTransactional();

    try {
      for (String pQuery : bQueries) {
        var stat = Asserts.notNull(stats.get(pQuery));

        try {
          var updateCounts = stat.executeBatch();

          if (Arrays.stream(updateCounts).anyMatch(code -> code == Statement.EXECUTE_FAILED)) {
            throw new SQLException("Statement.EXECUTE_FAILED found for batch: " + pQuery);
          }

        } catch (BatchUpdateException ex) {
          ex.addSuppressed(new SQLException("Failed executing batch for: " + pQuery));
          throw ex;
        }
      }

      bQueries.clear();

    } catch (SQLException ex) {
      try {
        clearBatch();
      } catch (SQLException cbEx) {
        ex.addSuppressed(cbEx);
      }

      throw ex;
    }
  }

  public void clearBatch() throws java.sql.SQLException {
    assertTransactional();

    SQLException err = null;
    var queries = new ArrayList<>(bQueries);

    for (String pQuery : queries) {
      var stat = Asserts.notNull(stats.get(pQuery));

      try {
        stat.clearBatch();
        bQueries.remove(pQuery);

      } catch (SQLException ex) {
        if (err == null) {
          err = ex;
        } else {
          err.addSuppressed(ex);
        }
      }
    }

    if (err != null) {
      throw err;
    }
  }

  protected void addBatch(PreparedStatementImpl stat, String pQuery) throws java.sql.SQLException {
    assertTransactional();

    stat.addBatch();
    bQueries.add(pQuery);
  }

  protected void assertNoBatchConflict(String pQuery, boolean batchMode) throws java.sql.SQLException {
    if (!batchMode && bQueries.contains(pQuery)) {
      throw new SQLException(
          "Cannot execute query normally while a pending batch exists. Call executeBatch() or clearBatch() first.");
    }
  }

  // Transaction

  public boolean isTransactional() throws java.sql.SQLException {
    return !conn.getAutoCommit();
  }

  public void commit() throws java.sql.SQLException {
    assertTransactional();

    if (!bQueries.isEmpty()) {
      throw new SQLException("Pending batches exist. Call executeBatch() or clearBatch() before commit().");
    }

    conn.commit();
  }

  public void rollback() throws java.sql.SQLException {
    assertTransactional();

    if (!bQueries.isEmpty()) {
      throw new SQLException("Pending batches exist. Call executeBatch() or clearBatch() before rollback().");
    }

    conn.rollback();
  }

  protected void assertTransactional() throws java.sql.SQLException {
    if (conn.getAutoCommit()) {
      throw new SQLException("DbContext requires autoCommit to remain disabled.");
    }
  }

  // AutoCloseable

  private boolean closed;

  @Override
  public void close() throws java.sql.SQLException {
    if (closed) {
      return;
    }

    SQLException err = null;
    var restoreAutoCommit = true;
    var closeSucceeded = false;

    try {
      // Roll back any uncommitted transaction owned by this DbContext.
      try {
        if (!conn.getAutoCommit()) {
          conn.rollback();
        }

      } catch (SQLException ex) {
        err = ex;

        // Do not call setAutoCommit(true) after a failed rollback,
        // because some drivers may commit the active transaction.
        restoreAutoCommit = false;
      }

      // Close cached statements in reverse order.
      // Remove only statements that successfully close.
      var statEntries = new ArrayList<>(stats.entrySet());

      for (var i = statEntries.size() - 1; i >= 0; i--) {
        var entry = statEntries.get(i);

        try {
          entry.getValue().close();

          stats.remove(entry.getKey());
          bQueries.remove(entry.getKey());

        } catch (SQLException ex) {
          if (err == null) {
            err = ex;
          } else {
            err.addSuppressed(ex);
          }
        }
      }

      // Restore autoCommit only after all statements have closed.
      // If statement cleanup failed, DbContext remains active and
      // retains control of the transactional connection for retry.
      if (restoreAutoCommit && stats.isEmpty()) {
        try {
          if (!conn.getAutoCommit()) {
            conn.setAutoCommit(true);
          }

        } catch (SQLException ex) {
          restoreAutoCommit = false;

          if (err == null) {
            err = ex;
          } else {
            err.addSuppressed(ex);
          }
        }
      }

      closeSucceeded = stats.isEmpty() && restoreAutoCommit;

    } finally {
      if (closeSucceeded) {
        bQueries.clear();
        closed = true;
      }
    }

    if (err != null) {
      throw err;
    }
  }

  // PreparedStatement cache

  protected PreparedStatementImpl prepareStatement(String pQuery, Map<String, Object> params)
      throws java.sql.SQLException {
    return prepareStatement(pQuery, params, false);
  }

  protected PreparedStatementImpl prepareStatement(String pQuery, Map<String, Object> params, boolean batchMode)
      throws java.sql.SQLException {

    assertNoBatchConflict(pQuery, batchMode);

    var query = new SqlQuery(pQuery);
    var stat = stats.get(pQuery);

    if (stat == null) {
      stat = conn.prepareStatement(query);
      stats.put(pQuery, stat);

    } else {
      stat.clearParameters();
    }

    if (params != null) {
      JdbcUtils.setParameters(stat, query, params);
    }
    return stat;
  }
}
