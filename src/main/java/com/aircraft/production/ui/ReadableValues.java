package com.aircraft.production.ui;

import javafx.util.StringConverter;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public final class ReadableValues {
    private static final Map<String, String> LABELS = new HashMap<>();

    static {
        LABELS.put("engineer", "Инженер");
        LABELS.put("technologist", "Технолог");
        LABELS.put("technician", "Техник");
        LABELS.put("worker", "Рабочий");

        LABELS.put("assembler", "Сборщик");
        LABELS.put("turner", "Токарь");
        LABELS.put("locksmith", "Слесарь");
        LABELS.put("welder", "Сварщик");
        LABELS.put("other", "Другая");

        LABELS.put("in_assembly", "На сборке");
        LABELS.put("in_testing", "На испытаниях");
        LABELS.put("completed", "Завершено");

        LABELS.put("pending", "Ожидает");
        LABELS.put("in_progress", "В работе");
        LABELS.put("passed", "Пройдено");
        LABELS.put("failed", "Не пройдено");

        LABELS.put("laboratory", "Лаборатория");
        LABELS.put("polygon", "Полигон");

        LABELS.put("operational", "В работе");
        LABELS.put("maintenance", "Обслуживание");
        LABELS.put("decommissioned", "Списано");

        LABELS.put("hire", "Прием");
        LABELS.put("dismiss", "Увольнение");
        LABELS.put("transfer", "Перевод");
        LABELS.put("promotion", "Повышение");
        LABELS.put("brigade_change", "Смена бригады");

        LABELS.put("integer", "Целое число");
        LABELS.put("decimal", "Дробное число");
        LABELS.put("text", "Текст");
    }

    private ReadableValues() {
    }

    public static String label(Object value) {
        if (value == null) {
            return "";
        }
        String key = Objects.toString(value, "");
        return LABELS.getOrDefault(key, key);
    }

    public static StringConverter<String> enumConverter() {
        return new StringConverter<>() {
            @Override
            public String toString(String value) {
                return label(value);
            }

            @Override
            public String fromString(String value) {
                return value;
            }
        };
    }
}
