package com.aircraft.production.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class NamedParameterStatement implements AutoCloseable {
    private final PreparedStatement statement;
    private final Map<String, List<Integer>> parameterIndexes;

    public NamedParameterStatement(Connection connection, String sql) throws SQLException {
        ParsedSql parsed = parse(sql);
        this.statement = connection.prepareStatement(parsed.sql());
        this.parameterIndexes = parsed.parameterIndexes();
    }

    public PreparedStatement statement() {
        return statement;
    }

    public void setObject(String name, Object value) throws SQLException {
        List<Integer> indexes = parameterIndexes.get(name);
        if (indexes == null) {
            return;
        }
        for (Integer index : indexes) {
            if (value == null) {
                statement.setNull(index, sqlTypeFor(name));
            } else {
                statement.setObject(index, value);
            }
        }
    }

    private static int sqlTypeFor(String parameterName) {
        if (parameterName.endsWith("_id")) {
            return Types.INTEGER;
        }
        if (parameterName.endsWith("_date") || parameterName.equals("date_from") || parameterName.equals("date_to")) {
            return Types.DATE;
        }
        if (parameterName.endsWith("_datetime") || parameterName.equals("period_start") || parameterName.equals("period_end")) {
            return Types.TIMESTAMP;
        }
        if (parameterName.startsWith("is_")) {
            return Types.BOOLEAN;
        }
        return Types.VARCHAR;
    }

    @Override
    public void close() throws SQLException {
        statement.close();
    }

    private static ParsedSql parse(String sql) {
        StringBuilder parsed = new StringBuilder(sql.length());
        Map<String, List<Integer>> indexes = new HashMap<>();
        boolean inSingleQuote = false;
        boolean inDoubleQuote = false;
        int parameterIndex = 1;

        for (int i = 0; i < sql.length(); i++) {
            char c = sql.charAt(i);

            if (c == '\'' && !inDoubleQuote) {
                inSingleQuote = !inSingleQuote;
                parsed.append(c);
                continue;
            }
            if (c == '"' && !inSingleQuote) {
                inDoubleQuote = !inDoubleQuote;
                parsed.append(c);
                continue;
            }

            if (!inSingleQuote && !inDoubleQuote && c == ':' && i + 1 < sql.length()
                    && Character.isJavaIdentifierStart(sql.charAt(i + 1))
                    && (i == 0 || sql.charAt(i - 1) != ':')) {
                int start = i + 1;
                int end = start + 1;
                while (end < sql.length() && Character.isJavaIdentifierPart(sql.charAt(end))) {
                    end++;
                }
                String name = sql.substring(start, end);
                indexes.computeIfAbsent(name, ignored -> new ArrayList<>()).add(parameterIndex++);
                parsed.append('?');
                i = end - 1;
            } else {
                parsed.append(c);
            }
        }
        return new ParsedSql(parsed.toString(), indexes);
    }

    private record ParsedSql(String sql, Map<String, List<Integer>> parameterIndexes) {
    }
}
