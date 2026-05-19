package com.aircraft.production.db;

import java.sql.SQLException;

public final class DbErrors {
    private DbErrors() {
    }

    public static String userMessage(SQLException e) {
        String message = e.getMessage();
        String state = e.getSQLState();
        String detail = firstLine(message);

        if ("23505".equals(state)) {
            return "Такая запись уже существует. Проверьте поля, которые должны быть уникальными.\n\n" + detail;
        }
        if ("23503".equals(state)) {
            return "Запись связана с другими данными или ссылается на несуществующую запись.\n\n" + detail;
        }
        if ("23514".equals(state)) {
            return "Данные нарушают ограничение таблицы. Проверьте даты, статусы и числовые диапазоны.\n\n" + detail;
        }
        if ("P0001".equals(state)) {
            return detail;
        }
        if ("28P01".equals(state) || "08001".equals(state) || "08006".equals(state)) {
            return "Не удалось подключиться к PostgreSQL. Проверьте `.env`, пароль, host и port.\n\n" + detail;
        }
        return detail;
    }

    private static String firstLine(String message) {
        if (message == null || message.isBlank()) {
            return "Неизвестная ошибка БД.";
        }
        int index = message.indexOf('\n');
        return index >= 0 ? message.substring(0, index) : message;
    }
}
