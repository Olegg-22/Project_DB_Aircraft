package com.aircraft.production.db;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public record DatabaseConfig(String url, String user, String password, String schema) {
    public static DatabaseConfig load() {
        Map<String, String> values = new HashMap<>();
        Path env = Path.of(".env");
        if (Files.exists(env)) {
            try {
                for (String line : Files.readAllLines(env, StandardCharsets.UTF_8)) {
                    String trimmed = line.trim();
                    if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                        continue;
                    }
                    int idx = trimmed.indexOf('=');
                    if (idx <= 0) {
                        continue;
                    }
                    values.put(trimmed.substring(0, idx).trim(), unquote(trimmed.substring(idx + 1).trim()));
                }
            } catch (IOException e) {
                throw new IllegalStateException("Не удалось прочитать .env: " + e.getMessage(), e);
            }
        }

        String url = value(values, "DB_URL", "jdbc:postgresql://localhost:5432/postgres");
        String user = value(values, "DB_USER", "postgres");
        String password = value(values, "DB_PASSWORD", "");
        String schema = value(values, "DB_SCHEMA", "public");
        return new DatabaseConfig(url, user, password, schema);
    }

    private static String value(Map<String, String> values, String key, String fallback) {
        String system = System.getenv(key);
        if (system != null && !system.isBlank()) {
            return system;
        }
        return values.getOrDefault(key, fallback);
    }

    private static String unquote(String value) {
        if (value.length() >= 2 && ((value.startsWith("\"") && value.endsWith("\""))
                || (value.startsWith("'") && value.endsWith("'")))) {
            return value.substring(1, value.length() - 1);
        }
        return value;
    }
}
