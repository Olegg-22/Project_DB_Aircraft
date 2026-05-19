package com.aircraft.production.db;

import java.sql.SQLException;
import java.util.Locale;

public final class DbErrors {
    private DbErrors() {
    }

    public static String userMessage(SQLException e) {
        String message = fullMessage(e);
        String state = e.getSQLState();
        String normalized = message == null ? "" : message.toLowerCase(Locale.ROOT);

        if ("23505".equals(state)) {
            return "Такая запись уже есть.\n\nПроверьте поля с уникальными значениями: название, серийный номер, порядок этапа или связку выбранных записей.";
        }
        if ("23503".equals(state)) {
            if (normalized.contains("delete") || normalized.contains("update") || normalized.contains("удал")) {
                return "Эту запись нельзя удалить или изменить, потому что она уже используется в других данных.\n\n"
                        + foreignKeyAdvice(normalized)
                        + "Сначала удалите или переназначьте связанные записи, затем повторите действие.";
            }
            return "Выбрана связанная запись, которой уже нет в базе или которая не подходит для этой операции.\n\n"
                    + foreignKeyAdvice(normalized)
                    + "Обновите таблицу и выберите значение из списка заново.";
        }
        if ("23514".equals(state)) {
            return checkConstraintMessage(normalized);
        }
        if ("23502".equals(state)) {
            return "Не заполнено обязательное поле.\n\nЗаполните все поля со звездочкой и повторите сохранение.";
        }
        if ("22P02".equals(state)) {
            return "Одно из значений имеет неверный формат.\n\nПроверьте числа, даты и выбранные значения в списках.";
        }
        if ("P0001".equals(state)) {
            return triggerMessage(message);
        }
        if ("28P01".equals(state) || "08001".equals(state) || "08006".equals(state)) {
            return "Не удалось подключиться к PostgreSQL.\n\nПроверьте, что сервер запущен, а в файле .env правильно указаны адрес, порт, база, пользователь и пароль.";
        }
        if ("42P01".equals(state)) {
            return "В базе данных нет нужной таблицы.\n\nСначала примените Create_table.sql и SQL-файлы из папки triggers.";
        }
        if ("42703".equals(state)) {
            return "Структура базы отличается от ожидаемой приложением.\n\nПроверьте, что схема создана из актуального Create_table.sql.";
        }
        return "Операция не выполнена.\n\nПроверьте заполненные поля и связанные записи. Если ошибка повторится, обновите таблицу и попробуйте снова.";
    }

    private static String fullMessage(SQLException e) {
        StringBuilder builder = new StringBuilder();
        SQLException current = e;
        while (current != null) {
            if (current.getMessage() != null) {
                builder.append(current.getMessage()).append('\n');
            }
            current = current.getNextException();
        }
        return builder.toString();
    }

    private static String checkConstraintMessage(String normalized) {
        if (normalized.contains("chk_employee_dates")) {
            return "Проверьте даты сотрудника.\n\nДата приема должна быть позже даты рождения, а дата увольнения не может быть раньше даты приема.";
        }
        if (normalized.contains("chk_product_dates")) {
            return "Проверьте даты изделия.\n\nДата окончания сборки не может быть раньше даты начала.";
        }
        if (normalized.contains("chk_progress_dates")) {
            return "Статус этапа сборки не совпадает с датами.\n\nДля 'Ожидает' даты должны быть пустыми. Для 'В работе' нужна дата начала. Для 'Завершено' нужны даты начала и окончания.";
        }
        if (normalized.contains("chk_test_dates")) {
            return "Статус испытания не совпадает с датами.\n\nДля 'Ожидает' даты должны быть пустыми. Для 'В работе' нужна дата начала. Для завершенного испытания нужны начало и окончание.";
        }
        if (normalized.contains("safety_clearance_level")) {
            return "Уровень допуска должен быть от 1 до 5.";
        }
        if (normalized.contains("grade")) {
            return "Разряд рабочего должен быть от 1 до 6.";
        }
        if (normalized.contains("step_order")) {
            return "Порядок этапа должен быть положительным числом.";
        }
        return "Данные не проходят проверку.\n\nПроверьте даты, статусы, разряды, уровни допуска и порядок этапов.";
    }

    private static String foreignKeyAdvice(String normalized) {
        if (normalized.contains("assembly_progress")) {
            return "Запись связана с ходом сборки. Проверьте таблицу 'Ход сборки'.\n\n";
        }
        if (normalized.contains("assembly_plan")) {
            return "Запись связана с планом сборки. Проверьте таблицу 'План сборки'.\n\n";
        }
        if (normalized.contains("test_equipment")) {
            return "Запись связана с оборудованием испытаний. Проверьте таблицу 'Оборудование испытаний'.\n\n";
        }
        if (normalized.contains("test_tester")) {
            return "Запись связана с участниками испытаний. Проверьте таблицу 'Участники испытаний'.\n\n";
        }
        if (normalized.contains("test_plan")) {
            return "Запись связана с планом испытаний. Проверьте таблицу 'План испытаний'.\n\n";
        }
        if (normalized.contains("test")) {
            return "Запись связана с испытаниями. Проверьте таблицу 'Испытания'.\n\n";
        }
        if (normalized.contains("worker") || normalized.contains("brigade")) {
            return "Запись связана с бригадами или рабочими. Проверьте таблицы 'Бригады' и 'Рабочие'.\n\n";
        }
        if (normalized.contains("product_type_attribute_value")) {
            return "Запись связана со значениями атрибутов видов изделий. Проверьте таблицу 'Значения атрибутов видов'.\n\n";
        }
        if (normalized.contains("product_type") || normalized.contains("product")) {
            return "Запись связана с изделиями или видами изделий. Проверьте таблицы 'Изделия' и 'Виды изделий'.\n\n";
        }
        if (normalized.contains("section") || normalized.contains("workshop")) {
            return "Запись связана с цехами или участками. Проверьте таблицы 'Цеха' и 'Участки'.\n\n";
        }
        return "";
    }

    private static String triggerMessage(String message) {
        if (message == null || message.isBlank()) {
            return "Операция нарушает правило базы данных.";
        }
        String cleaned = message
                .replace("ERROR:", "")
                .replace("ОШИБКА:", "")
                .replaceAll("\\(employee_id=\\d+\\)", "")
                .replaceAll("employee_id=\\d+", "выбранный сотрудник")
                .replaceAll("product_id=\\d+", "выбранное изделие")
                .replaceAll("product_type_id=\\d+", "выбранный вид изделия")
                .replaceAll("brigade_id=\\d+", "выбранная бригада")
                .trim();
        int lineBreak = cleaned.indexOf('\n');
        if (lineBreak >= 0) {
            cleaned = cleaned.substring(0, lineBreak).trim();
        }
        if (cleaned.endsWith(".")) {
            return cleaned;
        }
        return cleaned + ".";
    }
}
