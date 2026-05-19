package com.aircraft.production.model;

import java.util.Objects;

public record LookupOption(Object id, String label) {
    public static final LookupOption EMPTY = new LookupOption(null, "Не выбрано");

    @Override
    public String toString() {
        return label;
    }

    public boolean matches(Object value) {
        if (id == null && value == null) {
            return true;
        }
        if (id == null || value == null) {
            return false;
        }
        return Objects.equals(String.valueOf(id), String.valueOf(value));
    }
}
