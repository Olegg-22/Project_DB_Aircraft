package com.aircraft.production.model;

import java.util.List;

public record ParameterConfig(
        String name,
        String label,
        ParameterKind kind,
        boolean required,
        String lookupKey,
        List<String> enumValues
) {
    public static ParameterConfig lookup(String name, String label, String lookupKey, boolean required) {
        return new ParameterConfig(name, label, ParameterKind.LOOKUP, required, lookupKey, List.of());
    }

    public static ParameterConfig date(String name, String label, boolean required) {
        return new ParameterConfig(name, label, ParameterKind.DATE, required, null, List.of());
    }

    public static ParameterConfig dateStartTs(String name, String label, boolean required) {
        return new ParameterConfig(name, label, ParameterKind.DATE_START_TIMESTAMP, required, null, List.of());
    }

    public static ParameterConfig dateEndTs(String name, String label, boolean required) {
        return new ParameterConfig(name, label, ParameterKind.DATE_END_TIMESTAMP, required, null, List.of());
    }

    public static ParameterConfig text(String name, String label, boolean required) {
        return new ParameterConfig(name, label, ParameterKind.TEXT, required, null, List.of());
    }

    public static ParameterConfig integer(String name, String label, boolean required) {
        return new ParameterConfig(name, label, ParameterKind.INTEGER, required, null, List.of());
    }

    public static ParameterConfig enumeration(String name, String label, boolean required, String... values) {
        return new ParameterConfig(name, label, ParameterKind.ENUM, required, null, List.of(values));
    }
}
