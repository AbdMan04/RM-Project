package com.rms.factory;

import com.rms.exception.DataAccessException;

import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Reads field values from the current row of a JDBC {@link ResultSet}. */
public class ResultSetFieldSource implements FieldSource {

    private final ResultSet resultSet;
    private final Set<String> columns = new HashSet<>();

    public ResultSetFieldSource(ResultSet resultSet) throws SQLException {
        this.resultSet = resultSet;
        ResultSetMetaData meta = resultSet.getMetaData();
        for (int i = 1; i <= meta.getColumnCount(); i++) {
            columns.add(meta.getColumnLabel(i).toLowerCase(Locale.ROOT));
        }
    }

    @Override
    public String get(String field) {
        if (!columns.contains(field.toLowerCase(Locale.ROOT))) {
            return null;
        }
        try {
            return resultSet.getString(field);
        } catch (SQLException e) {
            throw new DataAccessException(e);
        }
    }
}
