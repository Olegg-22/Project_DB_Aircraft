package com.aircraft.production.ui;

import com.aircraft.production.model.QueryResult;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Objects;

public final class ResultTables {
    private static final DateTimeFormatter TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private ResultTables() {
    }

    public static void fill(TableView<Map<String, Object>> table, QueryResult result) {
        table.getColumns().clear();
        for (String columnName : result.columns()) {
            TableColumn<Map<String, Object>, Object> column = new TableColumn<>(columnName);
            column.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(format(data.getValue().get(columnName))));
            column.setPrefWidth(Math.min(260, Math.max(130, columnName.length() * 11.0)));
            table.getColumns().add(column);
        }
        table.setItems(FXCollections.observableArrayList(result.rows()));
    }

    public static Object format(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof Boolean bool) {
            return bool ? "Да" : "Нет";
        }
        if (value instanceof Timestamp timestamp) {
            return TIMESTAMP_FORMAT.format(timestamp.toLocalDateTime());
        }
        if (value instanceof LocalDateTime dateTime) {
            return TIMESTAMP_FORMAT.format(dateTime);
        }
        return ReadableValues.label(Objects.toString(value, ""));
    }
}
