package com.rms.db;

import java.sql.Connection;
import java.sql.SQLException;

/** A unit of database work executed with a connection supplied by {@link Db}. */
@FunctionalInterface
public interface SqlWork<T> {
    T execute(Connection connection) throws SQLException;
}
