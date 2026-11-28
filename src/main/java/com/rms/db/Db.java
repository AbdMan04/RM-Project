package com.rms.db;

import com.rms.exception.DataAccessException;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLTransactionRollbackException;
import javax.sql.DataSource;

/**
 * Connection pool + transaction helper.
 *
 * <p>{@link #inTransaction(SqlWork)} is the single place where transactions are
 * started, committed and rolled back. Services put every multi-step write
 * (e.g. "lock resource, check overlap, insert reservation, insert history")
 * inside one call so it is atomic: either everything is saved or nothing is.</p>
 */
public final class Db {

    /** MySQL error code for a deadlock; the transaction can safely be retried. */
    private static final int MYSQL_DEADLOCK = 1213;
    /** MySQL error code for "lock wait timeout exceeded". */
    private static final int MYSQL_LOCK_WAIT_TIMEOUT = 1205;
    private static final int MAX_ATTEMPTS = 3;

    private static volatile HikariDataSource dataSource;

    private Db() {
    }

    public static synchronized void init(String url, String username, String password, int poolSize) {
        shutdown();
        HikariConfig config = new HikariConfig();
        // drivers inside a web application are not auto-registered with DriverManager, so name it explicitly
        config.setDriverClassName("com.mysql.cj.jdbc.Driver");
        config.setJdbcUrl(url);
        config.setUsername(username);
        config.setPassword(password);
        config.setMaximumPoolSize(poolSize);
        config.setMinimumIdle(Math.min(2, poolSize));
        config.setPoolName("rms-pool");
        config.setConnectionTimeout(10_000);
        config.setTransactionIsolation("TRANSACTION_READ_COMMITTED");
        config.addDataSourceProperty("cachePrepStmts", "true");
        config.addDataSourceProperty("useServerPrepStmts", "true");
        dataSource = new HikariDataSource(config);
    }

    public static synchronized void shutdown() {
        if (dataSource != null) {
            dataSource.close();
            dataSource = null;
        }
    }

    public static DataSource dataSource() {
        HikariDataSource ds = dataSource;
        if (ds == null) {
            throw new IllegalStateException("Database pool is not initialised");
        }
        return ds;
    }

    /** Runs read-only / single-statement work with auto-commit enabled. */
    public static <T> T withConnection(SqlWork<T> work) {
        try (Connection connection = dataSource().getConnection()) {
            return work.execute(connection);
        } catch (SQLException e) {
            throw new DataAccessException(e);
        }
    }

    /**
     * Runs the work inside one database transaction. Commits when the work
     * returns normally and rolls back on <em>any</em> exception, so business
     * rule violations thrown by services also undo partial writes. Deadlocks
     * are retried automatically.
     */
    public static <T> T inTransaction(SqlWork<T> work) {
        for (int attempt = 1; ; attempt++) {
            try (Connection connection = dataSource().getConnection()) {
                boolean previousAutoCommit = connection.getAutoCommit();
                connection.setAutoCommit(false);
                try {
                    T result = work.execute(connection);
                    connection.commit();
                    return result;
                } catch (SQLException | RuntimeException | Error e) {
                    rollbackQuietly(connection);
                    throw e;
                } finally {
                    connection.setAutoCommit(previousAutoCommit);
                }
            } catch (SQLException e) {
                if (isRetryable(e) && attempt < MAX_ATTEMPTS) {
                    continue;
                }
                throw new DataAccessException(e);
            }
        }
    }

    private static boolean isRetryable(SQLException e) {
        return e instanceof SQLTransactionRollbackException
                || e.getErrorCode() == MYSQL_DEADLOCK
                || e.getErrorCode() == MYSQL_LOCK_WAIT_TIMEOUT;
    }

    private static void rollbackQuietly(Connection connection) {
        try {
            connection.rollback();
        } catch (SQLException ignored) {
            // the original exception is more important
        }
    }
}
