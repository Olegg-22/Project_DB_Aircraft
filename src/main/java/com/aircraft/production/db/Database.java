package com.aircraft.production.db;

import com.aircraft.production.model.LookupOption;
import com.aircraft.production.model.QueryResult;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;

public final class Database {
    private final DatabaseConfig config;

    public Database(DatabaseConfig config) {
        this.config = config;
    }

    public DatabaseConfig config() {
        return config;
    }

    public Connection connect() throws SQLException {
        Properties properties = new Properties();
        properties.setProperty("user", config.user());
        properties.setProperty("password", config.password());
        properties.setProperty("stringtype", "unspecified");
        Connection connection = DriverManager.getConnection(config.url(), properties);
        if (config.schema() != null && !config.schema().isBlank()) {
            try (Statement statement = connection.createStatement()) {
                statement.execute("SET search_path TO " + quoteIdentifier(config.schema()));
            }
        }
        return connection;
    }

    public void testConnection() throws SQLException {
        try (Connection connection = connect();
             Statement statement = connection.createStatement();
             ResultSet ignored = statement.executeQuery("SELECT 1")) {
            // Connection check only.
        }
    }

    public QueryResult query(String sql, Map<String, Object> params) throws SQLException {
        try (Connection connection = connect();
             NamedParameterStatement statement = new NamedParameterStatement(connection, sql)) {
            bind(statement, params);
            try (ResultSet rs = statement.statement().executeQuery()) {
                return readResult(rs);
            }
        }
    }

    public int update(String sql, Map<String, Object> params) throws SQLException {
        try (Connection connection = connect();
             NamedParameterStatement statement = new NamedParameterStatement(connection, sql)) {
            bind(statement, params);
            return statement.statement().executeUpdate();
        }
    }

    public Object insertReturning(String sql, Map<String, Object> params, String returningColumn) throws SQLException {
        try (Connection connection = connect();
             NamedParameterStatement statement = new NamedParameterStatement(connection, sql)) {
            bind(statement, params);
            try (ResultSet rs = statement.statement().executeQuery()) {
                if (rs.next()) {
                    return rs.getObject(returningColumn);
                }
            }
            return null;
        }
    }

    public <T> T transaction(SqlTransaction<T> action) throws SQLException {
        try (Connection connection = connect()) {
            boolean previousAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                T result = action.run(connection);
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(previousAutoCommit);
            }
        }
    }

    public QueryResult query(Connection connection, String sql, Map<String, Object> params) throws SQLException {
        try (NamedParameterStatement statement = new NamedParameterStatement(connection, sql)) {
            bind(statement, params);
            try (ResultSet rs = statement.statement().executeQuery()) {
                return readResult(rs);
            }
        }
    }

    public int update(Connection connection, String sql, Map<String, Object> params) throws SQLException {
        try (NamedParameterStatement statement = new NamedParameterStatement(connection, sql)) {
            bind(statement, params);
            return statement.statement().executeUpdate();
        }
    }

    public Object singleValue(String sql, Map<String, Object> params) throws SQLException {
        QueryResult result = query(sql, params);
        if (result.rows().isEmpty() || result.columns().isEmpty()) {
            return null;
        }
        return result.rows().getFirst().get(result.columns().getFirst());
    }

    public List<LookupOption> lookup(String sql) throws SQLException {
        QueryResult result = query(sql, Map.of());
        List<LookupOption> options = new ArrayList<>();
        for (Map<String, Object> row : result.rows()) {
            Object id = row.get("id");
            Object label = row.get("label");
            options.add(new LookupOption(id, Objects.toString(label, "")));
        }
        return options;
    }

    private static void bind(NamedParameterStatement statement, Map<String, Object> params) throws SQLException {
        for (Map.Entry<String, Object> entry : params.entrySet()) {
            statement.setObject(entry.getKey(), entry.getValue());
        }
    }

    private static QueryResult readResult(ResultSet rs) throws SQLException {
        ResultSetMetaData meta = rs.getMetaData();
        List<String> columns = new ArrayList<>();
        for (int i = 1; i <= meta.getColumnCount(); i++) {
            columns.add(meta.getColumnLabel(i));
        }

        List<Map<String, Object>> rows = new ArrayList<>();
        while (rs.next()) {
            Map<String, Object> row = new LinkedHashMap<>();
            for (String column : columns) {
                row.put(column, rs.getObject(column));
            }
            rows.add(row);
        }
        return new QueryResult(columns, rows);
    }

    private static String quoteIdentifier(String value) {
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    @FunctionalInterface
    public interface SqlTransaction<T> {
        T run(Connection connection) throws SQLException;
    }
}
