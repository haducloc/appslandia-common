// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.jdbc;

import com.appslandia.common.utils.Asserts;
import com.appslandia.common.utils.STR;

/**
 *
 *
 * @author Loc Ha
 *
 */
public interface DatabaseActions {

  boolean resetIdentity(ConnectionImpl conn, String tableName) throws java.sql.SQLException;

  public static class MSSQLDatabaseActions implements DatabaseActions {

    @Override
    public boolean resetIdentity(ConnectionImpl conn, String tableName) throws java.sql.SQLException {
      var idPk = JdbcUtils.getPkIdentity(conn, null, null, tableName);
      if (idPk == null) {
        return false;
      }

      var dbDialect = conn.getDbDialect();
      var quotedTable = dbDialect.quoteIdentifier(tableName);
      var quotedIdPk = dbDialect.quoteIdentifier(idPk);

      var seedValue = conn.executeScalar("""
          SELECT CONVERT(BIGINT, IDENT_SEED(:0))
          """, new Object[] { quotedTable }, Long.class);

      var incrementValue = conn.executeScalar("""
          SELECT CONVERT(BIGINT, IDENT_INCR(:0))
          """, new Object[] { quotedTable }, Long.class);

      Asserts.notNull(seedValue);
      Asserts.notNull(incrementValue);

      Long curPk;

      if (incrementValue > 0) {
        curPk = conn.executeScalar(STR.fmt("SELECT MAX({}) FROM {}", quotedIdPk, quotedTable), Long.class);

      } else {
        curPk = conn.executeScalar(STR.fmt("SELECT MIN({}) FROM {}", quotedIdPk, quotedTable), Long.class);
      }

      if (curPk != null) {
        // Table has rows:
        // next identity = curPk + identity increment.
        conn.executeUpdate(STR.fmt("DBCC CHECKIDENT ('{}', RESEED, {})", quotedTable, curPk));

      } else {
        var lastValue = conn.executeScalar("""
            SELECT CONVERT(BIGINT, last_value)
            FROM sys.identity_columns
            WHERE object_id = OBJECT_ID(:0)
              AND name = :1
            """, new Object[] { quotedTable, idPk }, Long.class);

        // Brand-new / TRUNCATE:
        // first identity = reseed value.
        //
        // DELETE-empty:
        // next identity = reseed value + increment.
        var reseedValue = (lastValue == null) ? seedValue : seedValue - incrementValue;

        conn.executeUpdate(STR.fmt("DBCC CHECKIDENT ('{}', RESEED, {})", quotedTable, reseedValue));
      }
      return true;
    }
  }

  public static class MySQLDatabaseActions implements DatabaseActions {

    @Override
    public boolean resetIdentity(ConnectionImpl conn, String tableName) throws java.sql.SQLException {
      var idPk = JdbcUtils.getPkIdentity(conn, null, null, tableName);
      if (idPk == null) {
        return false;
      }

      var dbDialect = conn.getDbDialect();
      var quotedTable = dbDialect.quoteIdentifier(tableName);
      var quotedIdPk = dbDialect.quoteIdentifier(idPk);

      var curMaxPk = conn.executeScalar(STR.fmt("SELECT MAX({}) FROM {}", quotedIdPk, quotedTable), Long.class);

      var nextValue = (curMaxPk == null) ? 1L : curMaxPk + 1;
      conn.executeUpdate(STR.fmt("ALTER TABLE {} AUTO_INCREMENT = {}", quotedTable, nextValue));

      return true;
    }
  }

  public static class PostgreSQLDatabaseActions implements DatabaseActions {

    @Override
    public boolean resetIdentity(ConnectionImpl conn, String tableName) throws java.sql.SQLException {
      var idPk = JdbcUtils.getPkIdentity(conn, null, null, tableName);
      if (idPk == null) {
        return false;
      }

      var dbDialect = conn.getDbDialect();
      var quotedTable = dbDialect.quoteIdentifier(tableName);
      var quotedIdPk = dbDialect.quoteIdentifier(idPk);

      var seqName = conn.executeScalar("""
          SELECT pg_get_serial_sequence(:0, :1)
          """, new Object[] { quotedTable, idPk }, String.class);

      Asserts.notNull(seqName);

      var seqStart = conn.executeScalar("""
          SELECT seqstart
          FROM pg_sequence
          WHERE seqrelid = CAST(:0 AS regclass)
          """, new Object[] { seqName }, Long.class);

      var seqIncrement = conn.executeScalar("""
          SELECT seqincrement
          FROM pg_sequence
          WHERE seqrelid = CAST(:0 AS regclass)
          """, new Object[] { seqName }, Long.class);

      Asserts.notNull(seqStart);
      Asserts.notNull(seqIncrement);

      Long curPk;
      if (seqIncrement > 0) {
        curPk = conn.executeScalar(STR.fmt("SELECT MAX({}) FROM {}", quotedIdPk, quotedTable), Long.class);

      } else {
        curPk = conn.executeScalar(STR.fmt("SELECT MIN({}) FROM {}", quotedIdPk, quotedTable), Long.class);
      }

      var nextValue = (curPk == null) ? seqStart : curPk + seqIncrement;

      conn.executeScalar("""
          SELECT setval(CAST(:0 AS regclass), :1, false)
          """, new Object[] { seqName, nextValue }, Long.class);

      return true;
    }
  }
}
