package com.aircraft.production.ui;

import com.aircraft.production.db.Database;
import com.aircraft.production.db.DbErrors;
import com.aircraft.production.model.ColumnConfig;
import com.aircraft.production.model.ColumnKind;
import com.aircraft.production.model.LookupDef;
import com.aircraft.production.model.LookupOption;
import com.aircraft.production.model.QueryResult;
import com.aircraft.production.model.TableConfig;
import com.aircraft.production.model.TableRow;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

public final class TableEditorPane extends BorderPane {
    private static final DateTimeFormatter TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final Database database;
    private final Map<String, LookupDef> lookups;
    private final List<TableConfig> tables;

    private final ListView<TableConfig> tableList = new ListView<>();
    private final Label titleLabel = new Label("Выберите таблицу");
    private final Label helpLabel = UiUtil.hint("");
    private final TableView<TableRow> tableView = new TableView<>();
    private final Button refreshButton = new Button("Обновить");
    private final Button addButton = new Button("Добавить");
    private final Button editButton = new Button("Изменить");
    private final Button deleteButton = new Button("Удалить");
    private final TextField searchField = new TextField();
    private final Label countLabel = UiUtil.hint("");
    private final ObservableList<TableRow> tableRows = FXCollections.observableArrayList();
    private final FilteredList<TableRow> filteredRows = new FilteredList<>(tableRows, row -> true);
    private final SortedList<TableRow> sortedRows = new SortedList<>(filteredRows);

    private TableConfig currentTable;

    public TableEditorPane(Database database, Map<String, LookupDef> lookups, List<TableConfig> tables) {
        this.database = database;
        this.lookups = lookups;
        this.tables = tables;
        build();
    }

    private void build() {
        tableList.setItems(FXCollections.observableArrayList(tables));
        tableList.getStyleClass().add("sidebar");
        tableList.setPlaceholder(new Label("Для этой роли нет доступных таблиц"));
        tableList.getSelectionModel().selectedItemProperty().addListener((ignored, oldValue, table) -> showTable(table));

        titleLabel.getStyleClass().add("title");
        searchField.setPromptText("Поиск по открытой таблице");
        searchField.getStyleClass().add("search-field");
        searchField.textProperty().addListener((ignored, oldValue, newValue) -> applyFilter(newValue));
        HBox.setHgrow(searchField, Priority.ALWAYS);

        refreshButton.getStyleClass().add("secondary-button");
        addButton.getStyleClass().add("primary-button");
        editButton.getStyleClass().add("secondary-button");
        deleteButton.getStyleClass().add("danger-button");

        HBox toolbar = new HBox(8, searchField, refreshButton, addButton, editButton, deleteButton, countLabel);
        toolbar.getStyleClass().add("toolbar");
        toolbar.setPadding(new Insets(10, 0, 10, 0));

        refreshButton.setOnAction(event -> reloadCurrentTable());
        addButton.setOnAction(event -> addRow());
        editButton.setOnAction(event -> editRow());
        deleteButton.setOnAction(event -> deleteRow());
        sortedRows.comparatorProperty().bind(tableView.comparatorProperty());
        tableView.setItems(sortedRows);
        tableView.setPlaceholder(new Label("Нет данных для отображения"));

        VBox content = new VBox(8, titleLabel, helpLabel, toolbar, tableView);
        content.getStyleClass().add("content-pane");
        content.setPadding(new Insets(16));
        VBox.setVgrow(tableView, Priority.ALWAYS);

        SplitPane split = new SplitPane(tableList, content);
        split.setOrientation(Orientation.HORIZONTAL);
        split.setDividerPositions(0.24);
        setCenter(split);

        if (!tables.isEmpty()) {
            tableList.getSelectionModel().selectFirst();
        }
    }

    private void showTable(TableConfig table) {
        currentTable = table;
        tableView.getColumns().clear();
        tableRows.clear();
        searchField.clear();
        if (table == null) {
            titleLabel.setText("Выберите таблицу");
            helpLabel.setText("");
            return;
        }
        titleLabel.setText(table.title());
        helpLabel.setText(table.help());
        reloadCurrentTable();
    }

    private void reloadCurrentTable() {
        if (currentTable == null) {
            return;
        }
        try {
            QueryResult result = database.query(selectSql(currentTable), Map.of());
            List<TableRow> rows = new ArrayList<>();
            for (Map<String, Object> dbRow : result.rows()) {
                Map<String, Object> raw = new LinkedHashMap<>();
                Map<String, Object> display = new LinkedHashMap<>();
                for (ColumnConfig column : currentTable.columns()) {
                    raw.put(column.name(), dbRow.get(rawAlias(column)));
                    display.put(column.name(), dbRow.get(displayAlias(column)));
                }
                rows.add(new TableRow(raw, display));
            }
            fillTableColumns(currentTable);
            tableRows.setAll(rows);
            applyFilter(searchField.getText());
        } catch (SQLException e) {
            UiUtil.error("Не удалось загрузить таблицу", DbErrors.userMessage(e));
        }
    }

    private void fillTableColumns(TableConfig config) {
        tableView.getColumns().clear();
        for (ColumnConfig columnConfig : config.columns()) {
            if (!columnConfig.isVisible()) {
                continue;
            }
            TableColumn<TableRow, Object> column = new TableColumn<>(columnConfig.label());
            column.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(
                    ResultTables.format(data.getValue().displayValues().get(columnConfig.name()))));
            column.setPrefWidth(Math.min(240, Math.max(120, columnConfig.label().length() * 11.0)));
            column.setMinWidth(96);
            tableView.getColumns().add(column);
        }
    }

    private void applyFilter(String filter) {
        String needle = filter == null ? "" : filter.trim().toLowerCase();
        filteredRows.setPredicate(row -> {
            if (needle.isBlank()) {
                return true;
            }
            return row.displayValues().values().stream()
                    .map(ResultTables::format)
                    .map(String::valueOf)
                    .map(String::toLowerCase)
                    .anyMatch(value -> value.contains(needle));
        });
        updateCount();
    }

    private void updateCount() {
        if (filteredRows.size() == tableRows.size()) {
            countLabel.setText("Строк: " + tableRows.size());
        } else {
            countLabel.setText("Найдено: " + filteredRows.size() + " из " + tableRows.size());
        }
    }

    private String selectSql(TableConfig config) {
        List<String> parts = new ArrayList<>();
        for (ColumnConfig column : config.columns()) {
            String rawExpression = "src." + column.name();
            parts.add(rawExpression + " AS " + quoteAlias(rawAlias(column)));
            String displayExpression = column.kind() == ColumnKind.LOOKUP && column.displaySql() != null
                    ? String.format(column.displaySql(), rawExpression)
                    : rawExpression;
            parts.add(displayExpression + " AS " + quoteAlias(displayAlias(column)));
        }
        return "SELECT " + String.join(",\n       ", parts)
                + "\nFROM " + config.tableName() + " src"
                + (config.orderBy() == null || config.orderBy().isBlank() ? "" : "\nORDER BY " + config.orderBy());
    }

    private void addRow() {
        if (currentTable == null) {
            return;
        }
        if ("employee".equals(currentTable.tableName())) {
            showEmployeeDialog(null);
            return;
        }
        showGenericDialog(true, null);
    }

    private void editRow() {
        if (currentTable == null) {
            return;
        }
        TableRow selected = tableView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            UiUtil.info("Выберите запись", "Сначала выберите строку в таблице.");
            return;
        }
        if ("employee".equals(currentTable.tableName())) {
            showEmployeeDialog(selected);
            return;
        }
        long editableColumns = currentTable.columns().stream()
                .filter(column -> !column.isPrimaryKey() && column.isEditable())
                .count();
        if (editableColumns == 0) {
            UiUtil.info("Изменение недоступно", "В этой связующей таблице можно добавить или удалить строку.");
            return;
        }
        showGenericDialog(false, selected);
    }

    private void showGenericDialog(boolean inserting, TableRow row) {
        Dialog<Map<String, Object>> dialog = new Dialog<>();
        dialog.setTitle(inserting ? "Добавить запись" : "Изменить запись");
        dialog.setHeaderText(currentTable.title());
        ButtonType saveButton = new ButtonType("Сохранить", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButton, ButtonType.CANCEL);

        GridPane grid = UiUtil.formGrid();
        Map<ColumnConfig, Node> editors = new LinkedHashMap<>();
        int formRow = 0;
        for (ColumnConfig column : currentTable.columns()) {
            if (column.isAutoGenerated()) {
                continue;
            }
            Node editor = createColumnEditor(column, row == null ? null : row.rawValues().get(column.name()));
            if (!inserting && (column.isPrimaryKey() || !column.isEditable())) {
                editor.setDisable(true);
            }
            editors.put(column, editor);
            UiUtil.addFormRow(grid, formRow++, column.label() + (column.isRequired() ? " *" : ""), editor);
        }

        ScrollPane scrollPane = new ScrollPane(grid);
        scrollPane.setFitToWidth(true);
        scrollPane.setPrefViewportHeight(Math.min(520, Math.max(180, formRow * 48)));
        dialog.getDialogPane().setContent(scrollPane);

        Node okButton = dialog.getDialogPane().lookupButton(saveButton);
        okButton.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            try {
                Map<String, Object> values = collectColumnValues(editors, inserting);
                if (!inserting && row != null) {
                    for (ColumnConfig pk : currentTable.primaryKeys()) {
                        values.put(pk.name(), row.rawValues().get(pk.name()));
                    }
                }
                validate(currentTable.tableName(), values, inserting);
                if (inserting) {
                    insertRow(currentTable, values);
                } else {
                    updateRow(currentTable, values);
                }
                reloadCurrentTable();
            } catch (IllegalArgumentException e) {
                event.consume();
                UiUtil.error("Проверьте данные", e.getMessage());
            } catch (SQLException e) {
                event.consume();
                UiUtil.error("Не удалось сохранить запись", DbErrors.userMessage(e));
            }
        });

        dialog.showAndWait();
    }

    private Node createColumnEditor(ColumnConfig column, Object value) {
        if (column.kind() == ColumnKind.LOOKUP) {
            ComboBox<LookupOption> comboBox = new ComboBox<>();
            comboBox.setMaxWidth(Double.MAX_VALUE);
            try {
                List<LookupOption> options = database.lookup(lookups.get(column.lookupKey()).sql());
                if (!column.isRequired()) {
                    comboBox.getItems().add(LookupOption.EMPTY);
                }
                comboBox.getItems().addAll(options);
                comboBox.getSelectionModel().selectFirst();
                for (LookupOption option : comboBox.getItems()) {
                    if (option.matches(value)) {
                        comboBox.setValue(option);
                        break;
                    }
                }
            } catch (SQLException e) {
                UiUtil.error("Не удалось загрузить справочник", DbErrors.userMessage(e));
            }
            return comboBox;
        }
        if (column.kind() == ColumnKind.ENUM) {
            ComboBox<String> comboBox = new ComboBox<>(FXCollections.observableArrayList(column.enumValues()));
            comboBox.setConverter(ReadableValues.enumConverter());
            comboBox.setMaxWidth(Double.MAX_VALUE);
            if (!column.isRequired()) {
                comboBox.getItems().add(0, "");
            }
            comboBox.setValue(value == null ? (comboBox.getItems().isEmpty() ? "" : comboBox.getItems().getFirst()) : String.valueOf(value));
            return comboBox;
        }
        if (column.kind() == ColumnKind.DATE) {
            DatePicker picker = new DatePicker(toLocalDate(value));
            picker.setMaxWidth(Double.MAX_VALUE);
            return picker;
        }
        if (column.kind() == ColumnKind.TIMESTAMP) {
            TextField field = new TextField(value == null ? "" : formatTimestamp(value));
            field.setPromptText("yyyy-MM-dd HH:mm");
            return field;
        }
        if (column.kind() == ColumnKind.BOOLEAN) {
            CheckBox checkBox = new CheckBox();
            checkBox.setSelected(value instanceof Boolean bool && bool);
            return checkBox;
        }
        if (column.kind() == ColumnKind.TEXTAREA) {
            TextArea area = new TextArea(value == null ? "" : String.valueOf(value));
            area.setPrefRowCount(3);
            return area;
        }
        TextField field = new TextField(value == null ? "" : String.valueOf(value));
        if (column.kind() == ColumnKind.INTEGER) {
            field.setPromptText("целое число");
        }
        if (column.kind() == ColumnKind.DECIMAL) {
            field.setPromptText("число");
        }
        return field;
    }

    private Map<String, Object> collectColumnValues(Map<ColumnConfig, Node> editors, boolean inserting) {
        Map<String, Object> values = new HashMap<>();
        for (Map.Entry<ColumnConfig, Node> entry : editors.entrySet()) {
            ColumnConfig column = entry.getKey();
            if (inserting && column.isAutoGenerated()) {
                continue;
            }
            Object value = columnValue(column, entry.getValue());
            if (column.isRequired() && value == null) {
                throw new IllegalArgumentException("Заполните поле \"" + column.label() + "\".");
            }
            values.put(column.name(), value);
        }
        return values;
    }

    private Object columnValue(ColumnConfig column, Node editor) {
        if (editor instanceof ComboBox<?> comboBox) {
            Object selected = comboBox.getValue();
            if (selected instanceof LookupOption option) {
                return option.id();
            }
            if (selected instanceof String text) {
                return text.isBlank() ? null : text;
            }
        }
        if (editor instanceof DatePicker picker) {
            return picker.getValue() == null ? null : Date.valueOf(picker.getValue());
        }
        if (editor instanceof CheckBox checkBox) {
            return checkBox.isSelected();
        }
        if (editor instanceof TextArea area) {
            String text = area.getText() == null ? "" : area.getText().trim();
            return text.isBlank() ? null : text;
        }
        if (editor instanceof TextField field) {
            String text = field.getText() == null ? "" : field.getText().trim();
            if (text.isBlank()) {
                return null;
            }
            if (column.kind() == ColumnKind.INTEGER) {
                try {
                    return Integer.parseInt(text);
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Поле \"" + column.label() + "\" должно быть целым числом.");
                }
            }
            if (column.kind() == ColumnKind.DECIMAL) {
                try {
                    return new BigDecimal(text.replace(',', '.'));
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Поле \"" + column.label() + "\" должно быть числом.");
                }
            }
            if (column.kind() == ColumnKind.TIMESTAMP) {
                try {
                    return Timestamp.valueOf(LocalDateTime.parse(text, TIMESTAMP_FORMAT));
                } catch (DateTimeParseException e) {
                    throw new IllegalArgumentException("Поле \"" + column.label() + "\" должно быть в формате yyyy-MM-dd HH:mm.");
                }
            }
            return text;
        }
        return null;
    }

    private void insertRow(TableConfig config, Map<String, Object> values) throws SQLException {
        List<ColumnConfig> insertColumns = config.columns().stream()
                .filter(column -> !column.isAutoGenerated())
                .toList();
        String columns = insertColumns.stream().map(ColumnConfig::name).collect(Collectors.joining(", "));
        String params = insertColumns.stream().map(column -> ":" + column.name()).collect(Collectors.joining(", "));
        database.update("INSERT INTO " + config.tableName() + " (" + columns + ") VALUES (" + params + ")", values);
    }

    private void updateRow(TableConfig config, Map<String, Object> values) throws SQLException {
        List<ColumnConfig> updatedColumns = config.columns().stream()
                .filter(column -> !column.isPrimaryKey() && column.isEditable())
                .toList();
        String setClause = updatedColumns.stream()
                .map(column -> column.name() + " = :" + column.name())
                .collect(Collectors.joining(", "));
        String whereClause = config.primaryKeys().stream()
                .map(column -> column.name() + " = :" + column.name())
                .collect(Collectors.joining(" AND "));
        database.update("UPDATE " + config.tableName() + " SET " + setClause + " WHERE " + whereClause, values);
    }

    private void deleteRow() {
        if (currentTable == null) {
            return;
        }
        TableRow selected = tableView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            UiUtil.info("Выберите запись", "Сначала выберите строку в таблице.");
            return;
        }
        if (!UiUtil.confirm("Удалить запись", "Удалить выбранную запись из таблицы \"" + currentTable.title() + "\"?")) {
            return;
        }
        try {
            Map<String, Object> params = new HashMap<>();
            for (ColumnConfig pk : currentTable.primaryKeys()) {
                params.put(pk.name(), selected.rawValues().get(pk.name()));
            }
            String whereClause = currentTable.primaryKeys().stream()
                    .map(column -> column.name() + " = :" + column.name())
                    .collect(Collectors.joining(" AND "));
            database.update("DELETE FROM " + currentTable.tableName() + " WHERE " + whereClause, params);
            reloadCurrentTable();
        } catch (SQLException e) {
            UiUtil.error("Не удалось удалить запись", DbErrors.userMessage(e));
        }
    }

    private void validate(String table, Map<String, Object> values, boolean inserting) throws SQLException {
        switch (table) {
            case "technician" -> between(values, "safety_clearance_level", 1, 5, "Допуск техника должен быть от 1 до 5.");
            case "worker" -> between(values, "grade", 1, 6, "Разряд рабочего должен быть от 1 до 6.");
            case "tester" -> between(values, "clearance_level", 1, 5, "Допуск испытателя должен быть от 1 до 5.");
            case "product" -> validateProduct(values);
            case "assembly_progress" -> validateAssemblyProgress(values);
            case "test" -> validateTest(values);
            case "assembly_plan" -> validateAssemblyPlan(values);
            case "product_type_attribute_value" -> validateProductTypeAttribute(values);
            case "test_equipment" -> validateTestEquipment(values);
            case "master" -> requireItr(values.get("employee_id"), "Мастером может быть только сотрудник ИТР.");
            case "workshop", "section" -> {
                if (values.get("head_id") != null) {
                    requireItr(values.get("head_id"), "Начальником может быть только инженер, технолог или техник.");
                }
            }
            case "brigade" -> validateBrigade(values, inserting);
            default -> {
                // Table-specific validation is not required.
            }
        }
    }

    private void validateProduct(Map<String, Object> values) {
        LocalDate start = toLocalDate(values.get("assembly_start_date"));
        LocalDate end = toLocalDate(values.get("assembly_end_date"));
        if (start != null && end != null && end.isBefore(start)) {
            throw new IllegalArgumentException("Дата окончания сборки не может быть раньше даты начала.");
        }
        if ("completed".equals(values.get("status")) && end == null) {
            throw new IllegalArgumentException("Для завершенного изделия укажите дату окончания сборки.");
        }
    }

    private void validateAssemblyProgress(Map<String, Object> values) throws SQLException {
        Object productId = values.get("product_id");
        Object productTypeId = values.get("product_type_id");
        Object planStepId = values.get("plan_step_id");
        Object brigadeId = values.get("brigade_id");
        if (productId != null && productTypeId != null && !exists("""
                SELECT 1 FROM product
                WHERE product_id = :product_id AND product_type_id = :product_type_id
                """, Map.of("product_id", productId, "product_type_id", productTypeId))) {
            throw new IllegalArgumentException("Выбранный вид изделия не соответствует выбранному изделию.");
        }
        if (planStepId != null && productTypeId != null && !exists("""
                SELECT 1 FROM assembly_plan
                WHERE plan_step_id = :plan_step_id AND product_type_id = :product_type_id
                """, Map.of("plan_step_id", planStepId, "product_type_id", productTypeId))) {
            throw new IllegalArgumentException("Этап плана сборки относится к другому виду изделия.");
        }
        if (planStepId != null && brigadeId != null && !exists("""
                SELECT 1
                FROM assembly_plan ap
                JOIN brigade b ON b.brigade_id = :brigade_id
                WHERE ap.plan_step_id = :plan_step_id
                  AND ap.section_id = b.section_id
                """, Map.of("plan_step_id", planStepId, "brigade_id", brigadeId))) {
            throw new IllegalArgumentException("Бригада должна работать на участке выбранного этапа сборки.");
        }
        validateProgressDates(values);
    }

    private void validateProgressDates(Map<String, Object> values) {
        String status = Objects.toString(values.get("status"), "");
        LocalDate start = toLocalDate(values.get("start_date"));
        LocalDate end = toLocalDate(values.get("end_date"));
        if ("pending".equals(status) && (start != null || end != null)) {
            throw new IllegalArgumentException("Для ожидающего этапа даты начала и окончания должны быть пустыми.");
        }
        if ("in_progress".equals(status) && (start == null || end != null)) {
            throw new IllegalArgumentException("Для этапа в работе укажите дату начала и оставьте дату окончания пустой.");
        }
        if ("completed".equals(status)) {
            if (start == null || end == null) {
                throw new IllegalArgumentException("Для завершенного этапа укажите даты начала и окончания.");
            }
            if (end.isBefore(start)) {
                throw new IllegalArgumentException("Дата окончания этапа не может быть раньше даты начала.");
            }
        }
    }

    private void validateTest(Map<String, Object> values) throws SQLException {
        Object productId = values.get("product_id");
        Object productTypeId = values.get("product_type_id");
        Object planTestId = values.get("plan_test_id");
        if (productId != null && productTypeId != null && !exists("""
                SELECT 1 FROM product
                WHERE product_id = :product_id AND product_type_id = :product_type_id
                """, Map.of("product_id", productId, "product_type_id", productTypeId))) {
            throw new IllegalArgumentException("Выбранный вид изделия не соответствует выбранному изделию.");
        }
        if (planTestId != null && productTypeId != null && !exists("""
                SELECT 1 FROM test_plan
                WHERE plan_test_id = :plan_test_id AND product_type_id = :product_type_id
                """, Map.of("plan_test_id", planTestId, "product_type_id", productTypeId))) {
            throw new IllegalArgumentException("Этап плана испытаний относится к другому виду изделия.");
        }
        validateTestDates(values);
    }

    private void validateTestDates(Map<String, Object> values) {
        String status = Objects.toString(values.get("status"), "");
        LocalDateTime start = toLocalDateTime(values.get("start_datetime"));
        LocalDateTime end = toLocalDateTime(values.get("end_datetime"));
        if ("pending".equals(status) && (start != null || end != null)) {
            throw new IllegalArgumentException("Для ожидающего испытания начало и окончание должны быть пустыми.");
        }
        if ("in_progress".equals(status) && (start == null || end != null)) {
            throw new IllegalArgumentException("Для испытания в работе укажите начало и оставьте окончание пустым.");
        }
        if (("passed".equals(status) || "failed".equals(status))) {
            if (start == null || end == null) {
                throw new IllegalArgumentException("Для завершенного испытания укажите начало и окончание.");
            }
            if (!end.isAfter(start)) {
                throw new IllegalArgumentException("Окончание испытания должно быть позже начала.");
            }
        }
    }

    private void validateAssemblyPlan(Map<String, Object> values) throws SQLException {
        if (asInt(values.get("step_order")) <= 0) {
            throw new IllegalArgumentException("Порядок этапа должен быть больше нуля.");
        }
        Object productTypeId = values.get("product_type_id");
        Object sectionId = values.get("section_id");
        if (productTypeId != null && sectionId != null && !exists("""
                SELECT 1
                FROM product_type pt
                JOIN section s ON s.section_id = :section_id
                WHERE pt.product_type_id = :product_type_id
                  AND pt.workshop_id = s.workshop_id
                """, Map.of("product_type_id", productTypeId, "section_id", sectionId))) {
            throw new IllegalArgumentException("Участок плана сборки должен принадлежать цеху, где собирается вид изделия.");
        }
    }

    private void validateProductTypeAttribute(Map<String, Object> values) throws SQLException {
        Object productTypeId = values.get("product_type_id");
        Object attributeId = values.get("attribute_id");
        if (productTypeId != null && attributeId != null && !exists("""
                SELECT 1
                FROM product_type pt
                JOIN category_attribute ca ON ca.attribute_id = :attribute_id
                WHERE pt.product_type_id = :product_type_id
                  AND pt.category_id = ca.category_id
                """, Map.of("product_type_id", productTypeId, "attribute_id", attributeId))) {
            throw new IllegalArgumentException("Атрибут должен принадлежать категории выбранного вида изделия.");
        }

        Object type = database.singleValue("""
                SELECT attribute_type::text
                FROM category_attribute
                WHERE attribute_id = :attribute_id
                """, Map.of("attribute_id", attributeId));
        String value = Objects.toString(values.get("value_text"), "");
        if ("integer".equals(type)) {
            try {
                Integer.parseInt(value);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Значение атрибута должно быть целым числом.");
            }
        }
        if ("decimal".equals(type)) {
            try {
                new BigDecimal(value.replace(',', '.'));
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Значение атрибута должно быть числом.");
            }
        }
    }

    private void validateTestEquipment(Map<String, Object> values) throws SQLException {
        Object testId = values.get("test_id");
        Object equipmentId = values.get("equipment_id");
        if (testId != null && equipmentId != null && !exists("""
                SELECT 1
                FROM test t
                JOIN test_plan tp ON tp.plan_test_id = t.plan_test_id
                                 AND tp.product_type_id = t.product_type_id
                JOIN equipment e ON e.equipment_id = :equipment_id
                WHERE t.test_id = :test_id
                  AND tp.laboratory_id = e.laboratory_id
                """, Map.of("test_id", testId, "equipment_id", equipmentId))) {
            throw new IllegalArgumentException("Оборудование должно принадлежать лаборатории выбранного испытания.");
        }
    }

    private void validateBrigade(Map<String, Object> values, boolean inserting) throws SQLException {
        Object foremanId = values.get("foreman_id");
        if (foremanId == null) {
            return;
        }
        if (inserting) {
            throw new IllegalArgumentException("Сначала создайте бригаду без бригадира, затем назначьте бригадира из состава этой бригады.");
        }
        Object brigadeId = values.get("brigade_id");
        if (!exists("""
                SELECT 1 FROM worker
                WHERE employee_id = :foreman_id AND brigade_id = :brigade_id
                """, Map.of("foreman_id", foremanId, "brigade_id", brigadeId))) {
            throw new IllegalArgumentException("Бригадир должен быть рабочим из этой же бригады.");
        }
    }

    private void requireItr(Object employeeId, String message) throws SQLException {
        if (employeeId == null) {
            return;
        }
        if (!exists("""
                SELECT 1 FROM employee
                WHERE employee_id = :employee_id
                  AND employee_type IN ('engineer', 'technologist', 'technician')
                """, Map.of("employee_id", employeeId))) {
            throw new IllegalArgumentException(message);
        }
    }

    private boolean exists(String sql, Map<String, Object> params) throws SQLException {
        QueryResult result = database.query("SELECT EXISTS (" + sql + ") AS ok", params);
        Object value = result.rows().isEmpty() ? false : result.rows().getFirst().get("ok");
        return value instanceof Boolean bool && bool;
    }

    private void between(Map<String, Object> values, String column, int min, int max, String message) {
        int value = asInt(values.get(column));
        if (value < min || value > max) {
            throw new IllegalArgumentException(message);
        }
    }

    private int asInt(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value == null) {
            return 0;
        }
        return Integer.parseInt(String.valueOf(value));
    }

    private void showEmployeeDialog(TableRow row) {
        boolean inserting = row == null;
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle(inserting ? "Добавить сотрудника" : "Изменить сотрудника");
        dialog.setHeaderText("Карточка сотрудника");
        ButtonType saveButton = new ButtonType("Сохранить", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButton, ButtonType.CANCEL);

        GridPane grid = UiUtil.formGrid();
        TextField lastName = new TextField(value(row, "last_name"));
        TextField firstName = new TextField(value(row, "first_name"));
        TextField middleName = new TextField(value(row, "middle_name"));
        DatePicker birthDate = new DatePicker(toLocalDate(raw(row, "birth_date")));
        DatePicker hireDate = new DatePicker(toLocalDate(raw(row, "hire_date")));
        DatePicker dismissalDate = new DatePicker(toLocalDate(raw(row, "dismissal_date")));
        ComboBox<String> typeBox = new ComboBox<>(FXCollections.observableArrayList(
                "engineer", "technologist", "technician", "worker"));
        typeBox.setMaxWidth(Double.MAX_VALUE);
        typeBox.setConverter(ReadableValues.enumConverter());
        typeBox.setValue(inserting ? "worker" : value(row, "employee_type"));
        typeBox.setDisable(!inserting);
        ComboBox<LookupOption> workshopBox = lookupBox("workshop", true, raw(row, "workshop_id"));

        VBox subtypeBox = new VBox(8);
        Map<String, Node> subtypeEditors = new LinkedHashMap<>();
        typeBox.valueProperty().addListener((ignored, oldValue, newValue) ->
                rebuildSubtypeEditors(subtypeBox, subtypeEditors, newValue, inserting ? null : raw(row, "employee_id")));

        int r = 0;
        UiUtil.addFormRow(grid, r++, "Фамилия *", lastName);
        UiUtil.addFormRow(grid, r++, "Имя *", firstName);
        UiUtil.addFormRow(grid, r++, "Отчество", middleName);
        UiUtil.addFormRow(grid, r++, "Дата рождения *", birthDate);
        UiUtil.addFormRow(grid, r++, "Дата приема *", hireDate);
        UiUtil.addFormRow(grid, r++, "Дата увольнения", dismissalDate);
        UiUtil.addFormRow(grid, r++, "Тип сотрудника *", typeBox);
        UiUtil.addFormRow(grid, r++, "Цех *", workshopBox);
        UiUtil.addFormRow(grid, r, "Профиль *", subtypeBox);
        rebuildSubtypeEditors(subtypeBox, subtypeEditors, typeBox.getValue(), inserting ? null : raw(row, "employee_id"));

        ScrollPane scrollPane = new ScrollPane(grid);
        scrollPane.setFitToWidth(true);
        scrollPane.setPrefViewportHeight(560);
        dialog.getDialogPane().setContent(scrollPane);

        Node okButton = dialog.getDialogPane().lookupButton(saveButton);
        okButton.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            try {
                Map<String, Object> employee = new HashMap<>();
                employee.put("employee_id", raw(row, "employee_id"));
                employee.put("last_name", requiredText(lastName, "Фамилия"));
                employee.put("first_name", requiredText(firstName, "Имя"));
                employee.put("middle_name", optionalText(middleName));
                employee.put("birth_date", dateValue(birthDate, "Дата рождения"));
                employee.put("hire_date", dateValue(hireDate, "Дата приема"));
                employee.put("dismissal_date", dismissalDate.getValue() == null ? null : Date.valueOf(dismissalDate.getValue()));
                employee.put("employee_type", typeBox.getValue());
                employee.put("workshop_id", lookupValue(workshopBox, "Цех"));

                Map<String, Object> subtype = collectEmployeeSubtype(typeBox.getValue(), subtypeEditors);
                validateEmployee(employee, subtype);
                saveEmployee(inserting, employee, subtype);
                reloadCurrentTable();
            } catch (IllegalArgumentException e) {
                event.consume();
                UiUtil.error("Проверьте данные", e.getMessage());
            } catch (SQLException e) {
                event.consume();
                UiUtil.error("Не удалось сохранить сотрудника", DbErrors.userMessage(e));
            }
        });

        dialog.showAndWait();
    }

    private void rebuildSubtypeEditors(VBox box, Map<String, Node> editors, String type, Object employeeId) {
        box.getChildren().clear();
        editors.clear();
        Map<String, Object> values = employeeId == null ? Map.of() : loadSubtype(type, employeeId);
        GridPane grid = UiUtil.formGrid();
        int row = 0;
        if ("engineer".equals(type)) {
            TextField specialization = new TextField(Objects.toString(values.get("specialization"), ""));
            TextField academicDegree = new TextField(Objects.toString(values.get("academic_degree"), ""));
            editors.put("specialization", specialization);
            editors.put("academic_degree", academicDegree);
            UiUtil.addFormRow(grid, row++, "Специализация *", specialization);
            UiUtil.addFormRow(grid, row, "Ученая степень", academicDegree);
        } else if ("technologist".equals(type)) {
            TextField area = new TextField(Objects.toString(values.get("technology_area"), ""));
            TextField level = new TextField(Objects.toString(values.get("certification_level"), ""));
            editors.put("technology_area", area);
            editors.put("certification_level", level);
            UiUtil.addFormRow(grid, row++, "Область технологии *", area);
            UiUtil.addFormRow(grid, row, "Сертификация *", level);
        } else if ("technician".equals(type)) {
            TextField qualification = new TextField(Objects.toString(values.get("equipment_qualification"), ""));
            TextField level = new TextField(Objects.toString(values.get("safety_clearance_level"), ""));
            level.setPromptText("1-5");
            editors.put("equipment_qualification", qualification);
            editors.put("safety_clearance_level", level);
            UiUtil.addFormRow(grid, row++, "Квалификация *", qualification);
            UiUtil.addFormRow(grid, row, "Допуск 1-5 *", level);
        } else {
            ComboBox<String> specialty = new ComboBox<>(FXCollections.observableArrayList(
                    "assembler", "turner", "locksmith", "welder", "other"));
            specialty.setMaxWidth(Double.MAX_VALUE);
            specialty.setConverter(ReadableValues.enumConverter());
            specialty.setValue(Objects.toString(values.getOrDefault("worker_specialty", "assembler"), "assembler"));
            TextField grade = new TextField(Objects.toString(values.get("grade"), ""));
            grade.setPromptText("1-6");
            ComboBox<LookupOption> brigade = lookupBox("brigade", false, values.get("brigade_id"));
            editors.put("worker_specialty", specialty);
            editors.put("grade", grade);
            editors.put("brigade_id", brigade);
            UiUtil.addFormRow(grid, row++, "Специальность *", specialty);
            UiUtil.addFormRow(grid, row++, "Разряд 1-6 *", grade);
            UiUtil.addFormRow(grid, row, "Бригада", brigade);
        }
        box.getChildren().add(grid);
    }

    private Map<String, Object> loadSubtype(String type, Object employeeId) {
        String table = switch (type) {
            case "engineer" -> "engineer";
            case "technologist" -> "technologist";
            case "technician" -> "technician";
            default -> "worker";
        };
        try {
            QueryResult result = database.query("SELECT * FROM " + table + " WHERE employee_id = :employee_id",
                    Map.of("employee_id", employeeId));
            return result.rows().isEmpty() ? Map.of() : result.rows().getFirst();
        } catch (SQLException e) {
            UiUtil.error("Не удалось загрузить профиль сотрудника", DbErrors.userMessage(e));
            return Map.of();
        }
    }

    private Map<String, Object> collectEmployeeSubtype(String type, Map<String, Node> editors) {
        Map<String, Object> values = new HashMap<>();
        if ("engineer".equals(type)) {
            values.put("specialization", requiredText((TextField) editors.get("specialization"), "Специализация"));
            values.put("academic_degree", optionalText((TextField) editors.get("academic_degree")));
        } else if ("technologist".equals(type)) {
            values.put("technology_area", requiredText((TextField) editors.get("technology_area"), "Область технологии"));
            values.put("certification_level", requiredText((TextField) editors.get("certification_level"), "Сертификация"));
        } else if ("technician".equals(type)) {
            values.put("equipment_qualification", requiredText((TextField) editors.get("equipment_qualification"), "Квалификация"));
            values.put("safety_clearance_level", parseInt((TextField) editors.get("safety_clearance_level"), "Допуск техника"));
        } else {
            values.put("worker_specialty", ((ComboBox<?>) editors.get("worker_specialty")).getValue());
            values.put("grade", parseInt((TextField) editors.get("grade"), "Разряд"));
            values.put("brigade_id", ((LookupOption) ((ComboBox<?>) editors.get("brigade_id")).getValue()).id());
        }
        return values;
    }

    private void validateEmployee(Map<String, Object> employee, Map<String, Object> subtype) {
        LocalDate birth = toLocalDate(employee.get("birth_date"));
        LocalDate hire = toLocalDate(employee.get("hire_date"));
        LocalDate dismiss = toLocalDate(employee.get("dismissal_date"));
        if (birth != null && hire != null && !hire.isAfter(birth)) {
            throw new IllegalArgumentException("Дата приема должна быть позже даты рождения.");
        }
        if (hire != null && dismiss != null && dismiss.isBefore(hire)) {
            throw new IllegalArgumentException("Дата увольнения не может быть раньше даты приема.");
        }
        if ("technician".equals(employee.get("employee_type"))) {
            int level = asInt(subtype.get("safety_clearance_level"));
            if (level < 1 || level > 5) {
                throw new IllegalArgumentException("Допуск техника должен быть от 1 до 5.");
            }
        }
        if ("worker".equals(employee.get("employee_type"))) {
            int grade = asInt(subtype.get("grade"));
            if (grade < 1 || grade > 6) {
                throw new IllegalArgumentException("Разряд рабочего должен быть от 1 до 6.");
            }
        }
    }

    private void saveEmployee(boolean inserting, Map<String, Object> employee, Map<String, Object> subtype) throws SQLException {
        database.transaction(connection -> {
            Object employeeId = employee.get("employee_id");
            if (inserting) {
                QueryResult result = database.query(connection, """
                        INSERT INTO employee (last_name, first_name, middle_name, birth_date, hire_date,
                                              dismissal_date, employee_type, workshop_id)
                        VALUES (:last_name, :first_name, :middle_name, :birth_date, :hire_date,
                                :dismissal_date, CAST(:employee_type AS employee_type_enum), :workshop_id)
                        RETURNING employee_id
                        """, employee);
                employeeId = result.rows().getFirst().get("employee_id");
                employee.put("employee_id", employeeId);
            } else {
                database.update(connection, """
                        UPDATE employee
                        SET last_name = :last_name,
                            first_name = :first_name,
                            middle_name = :middle_name,
                            birth_date = :birth_date,
                            hire_date = :hire_date,
                            dismissal_date = :dismissal_date,
                            workshop_id = :workshop_id
                        WHERE employee_id = :employee_id
                        """, employee);
            }
            upsertEmployeeSubtype(connection, Objects.toString(employee.get("employee_type")), employeeId, subtype);
            return null;
        });
    }

    private void upsertEmployeeSubtype(java.sql.Connection connection, String type, Object employeeId, Map<String, Object> subtype) throws SQLException {
        Map<String, Object> params = new HashMap<>(subtype);
        params.put("employee_id", employeeId);
        if ("engineer".equals(type)) {
            database.update(connection, """
                    INSERT INTO engineer (employee_id, specialization, academic_degree)
                    VALUES (:employee_id, :specialization, :academic_degree)
                    ON CONFLICT (employee_id) DO UPDATE
                    SET specialization = EXCLUDED.specialization,
                        academic_degree = EXCLUDED.academic_degree
                    """, params);
        } else if ("technologist".equals(type)) {
            database.update(connection, """
                    INSERT INTO technologist (employee_id, technology_area, certification_level)
                    VALUES (:employee_id, :technology_area, :certification_level)
                    ON CONFLICT (employee_id) DO UPDATE
                    SET technology_area = EXCLUDED.technology_area,
                        certification_level = EXCLUDED.certification_level
                    """, params);
        } else if ("technician".equals(type)) {
            database.update(connection, """
                    INSERT INTO technician (employee_id, equipment_qualification, safety_clearance_level)
                    VALUES (:employee_id, :equipment_qualification, :safety_clearance_level)
                    ON CONFLICT (employee_id) DO UPDATE
                    SET equipment_qualification = EXCLUDED.equipment_qualification,
                        safety_clearance_level = EXCLUDED.safety_clearance_level
                    """, params);
        } else {
            database.update(connection, """
                    INSERT INTO worker (employee_id, worker_specialty, grade, brigade_id)
                    VALUES (:employee_id, CAST(:worker_specialty AS worker_specialty_enum), :grade, :brigade_id)
                    ON CONFLICT (employee_id) DO UPDATE
                    SET worker_specialty = EXCLUDED.worker_specialty,
                        grade = EXCLUDED.grade,
                        brigade_id = EXCLUDED.brigade_id
                    """, params);
        }
    }

    private ComboBox<LookupOption> lookupBox(String lookupKey, boolean required, Object selectedValue) {
        ComboBox<LookupOption> comboBox = new ComboBox<>();
        comboBox.setMaxWidth(Double.MAX_VALUE);
        try {
            if (!required) {
                comboBox.getItems().add(LookupOption.EMPTY);
            }
            comboBox.getItems().addAll(database.lookup(lookups.get(lookupKey).sql()));
            comboBox.getSelectionModel().selectFirst();
            for (LookupOption option : comboBox.getItems()) {
                if (option.matches(selectedValue)) {
                    comboBox.setValue(option);
                    break;
                }
            }
        } catch (SQLException e) {
            UiUtil.error("Не удалось загрузить справочник", DbErrors.userMessage(e));
        }
        return comboBox;
    }

    private Object lookupValue(ComboBox<LookupOption> comboBox, String label) {
        LookupOption selected = comboBox.getValue();
        if (selected == null || selected.id() == null) {
            throw new IllegalArgumentException("Заполните поле \"" + label + "\".");
        }
        return selected.id();
    }

    private String requiredText(TextField field, String label) {
        String text = optionalText(field);
        if (text == null) {
            throw new IllegalArgumentException("Заполните поле \"" + label + "\".");
        }
        return text;
    }

    private String optionalText(TextField field) {
        String text = field.getText() == null ? "" : field.getText().trim();
        return text.isBlank() ? null : text;
    }

    private Date dateValue(DatePicker picker, String label) {
        if (picker.getValue() == null) {
            throw new IllegalArgumentException("Заполните поле \"" + label + "\".");
        }
        return Date.valueOf(picker.getValue());
    }

    private int parseInt(TextField field, String label) {
        String text = field.getText() == null ? "" : field.getText().trim();
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Поле \"" + label + "\" должно быть целым числом.");
        }
    }

    private Object raw(TableRow row, String column) {
        return row == null ? null : row.rawValues().get(column);
    }

    private String value(TableRow row, String column) {
        Object value = raw(row, column);
        return value == null ? "" : String.valueOf(value);
    }

    private static LocalDate toLocalDate(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Date date) {
            return date.toLocalDate();
        }
        if (value instanceof LocalDate date) {
            return date;
        }
        return LocalDate.parse(String.valueOf(value));
    }

    private static LocalDateTime toLocalDateTime(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Timestamp timestamp) {
            return timestamp.toLocalDateTime();
        }
        if (value instanceof LocalDateTime dateTime) {
            return dateTime;
        }
        return LocalDateTime.parse(String.valueOf(value).replace(' ', 'T'));
    }

    private static String formatTimestamp(Object value) {
        LocalDateTime dateTime = toLocalDateTime(value);
        return dateTime == null ? "" : TIMESTAMP_FORMAT.format(dateTime);
    }

    private static String rawAlias(ColumnConfig column) {
        return "__raw_" + column.name();
    }

    private static String displayAlias(ColumnConfig column) {
        return "__display_" + column.name();
    }

    private static String quoteAlias(String alias) {
        return "\"" + alias + "\"";
    }
}
