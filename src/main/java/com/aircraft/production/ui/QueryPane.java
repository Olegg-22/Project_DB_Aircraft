package com.aircraft.production.ui;

import com.aircraft.production.db.Database;
import com.aircraft.production.db.DbErrors;
import com.aircraft.production.model.LookupDef;
import com.aircraft.production.model.LookupOption;
import com.aircraft.production.model.ParameterConfig;
import com.aircraft.production.model.ParameterKind;
import com.aircraft.production.model.QueryDefinition;
import com.aircraft.production.model.QueryResult;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.sql.Date;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class QueryPane extends BorderPane {
    private final Database database;
    private final Map<String, LookupDef> lookups;
    private final List<QueryDefinition> queries;

    private final ListView<QueryDefinition> queryList = new ListView<>();
    private final Label titleLabel = new Label("Выберите запрос");
    private final Label descriptionLabel = UiUtil.hint("");
    private final GridPane form = UiUtil.formGrid();
    private final Button runButton = new Button("Выполнить");
    private final Label countLabel = UiUtil.hint("");
    private final TableView<Map<String, Object>> resultTable = new TableView<>();
    private final Map<String, Node> editors = new LinkedHashMap<>();

    public QueryPane(Database database, Map<String, LookupDef> lookups, List<QueryDefinition> queries) {
        this.database = database;
        this.lookups = lookups;
        this.queries = queries;
        build();
    }

    private void build() {
        queryList.setItems(FXCollections.observableArrayList(queries));
        queryList.getStyleClass().add("sidebar");
        queryList.setPlaceholder(new Label("Для этой роли нет доступных запросов"));
        queryList.getSelectionModel().selectedItemProperty().addListener((ignored, oldValue, query) -> showQuery(query));

        VBox header = new VBox(6, titleLabel, descriptionLabel);
        titleLabel.getStyleClass().add("title");

        HBox actions = new HBox(10, runButton, countLabel);
        runButton.getStyleClass().add("primary-button");
        runButton.setOnAction(event -> runSelectedQuery());
        resultTable.setPlaceholder(new Label("Выполните запрос, чтобы увидеть результат"));

        VBox content = new VBox(12, header, form, actions, resultTable);
        content.getStyleClass().add("content-pane");
        content.setPadding(new Insets(16));
        VBox.setVgrow(resultTable, Priority.ALWAYS);

        SplitPane split = new SplitPane(queryList, content);
        split.setOrientation(Orientation.HORIZONTAL);
        split.setDividerPositions(0.28);
        setCenter(split);

        if (!queries.isEmpty()) {
            queryList.getSelectionModel().selectFirst();
        }
    }

    private void showQuery(QueryDefinition query) {
        editors.clear();
        form.getChildren().clear();
        resultTable.getItems().clear();
        resultTable.getColumns().clear();
        countLabel.setText("");
        if (query == null) {
            return;
        }

        titleLabel.setText(query.id() + ". " + query.title());
        descriptionLabel.setText(query.description());
        int row = 0;
        for (ParameterConfig parameter : query.parameters()) {
            Node editor = createEditor(parameter);
            editors.put(parameter.name(), editor);
            UiUtil.addFormRow(form, row++, parameter.label() + (parameter.required() ? " *" : ""), editor);
        }
    }

    private Node createEditor(ParameterConfig parameter) {
        if (parameter.kind() == ParameterKind.LOOKUP) {
            ComboBox<LookupOption> comboBox = new ComboBox<>();
            comboBox.setMaxWidth(Double.MAX_VALUE);
            try {
                List<LookupOption> options = database.lookup(lookups.get(parameter.lookupKey()).sql());
                if (!parameter.required()) {
                    comboBox.getItems().add(LookupOption.EMPTY);
                }
                comboBox.getItems().addAll(options);
                comboBox.getSelectionModel().selectFirst();
            } catch (SQLException e) {
                UiUtil.error("Не удалось загрузить справочник", DbErrors.userMessage(e));
            }
            return comboBox;
        }
        if (parameter.kind() == ParameterKind.ENUM) {
            ComboBox<String> comboBox = new ComboBox<>(FXCollections.observableArrayList(parameter.enumValues()));
            comboBox.setConverter(ReadableValues.enumConverter());
            comboBox.setMaxWidth(Double.MAX_VALUE);
            if (!parameter.required()) {
                comboBox.getItems().add(0, "");
            }
            comboBox.getSelectionModel().selectFirst();
            return comboBox;
        }
        if (parameter.kind() == ParameterKind.DATE
                || parameter.kind() == ParameterKind.DATE_START_TIMESTAMP
                || parameter.kind() == ParameterKind.DATE_END_TIMESTAMP) {
            DatePicker picker = new DatePicker();
            picker.setMaxWidth(Double.MAX_VALUE);
            return picker;
        }
        TextField field = new TextField();
        field.setPromptText(parameter.kind() == ParameterKind.INTEGER ? "целое число" : "");
        return field;
    }

    private void runSelectedQuery() {
        QueryDefinition query = queryList.getSelectionModel().getSelectedItem();
        if (query == null) {
            return;
        }

        try {
            Map<String, Object> params = collectParams(query);
            QueryResult result = database.query(query.sql(), params);
            ResultTables.fill(resultTable, result);
            countLabel.setText("Строк: " + result.rows().size());
        } catch (IllegalArgumentException e) {
            UiUtil.error("Проверьте параметры", e.getMessage());
        } catch (SQLException e) {
            UiUtil.error("Ошибка выполнения запроса", DbErrors.userMessage(e));
        }
    }

    private Map<String, Object> collectParams(QueryDefinition query) {
        Map<String, Object> params = new HashMap<>();
        for (ParameterConfig parameter : query.parameters()) {
            Node editor = editors.get(parameter.name());
            Object value = editorValue(parameter, editor);
            if (parameter.required() && value == null) {
                throw new IllegalArgumentException("Заполните поле \"" + parameter.label() + "\".");
            }
            params.put(parameter.name(), value);
        }
        return params;
    }

    @SuppressWarnings("unchecked")
    private Object editorValue(ParameterConfig parameter, Node editor) {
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
            LocalDate date = picker.getValue();
            if (date == null) {
                return null;
            }
            if (parameter.kind() == ParameterKind.DATE_START_TIMESTAMP) {
                return Timestamp.valueOf(date.atStartOfDay());
            }
            if (parameter.kind() == ParameterKind.DATE_END_TIMESTAMP) {
                return Timestamp.valueOf(date.atTime(LocalTime.MAX.withNano(0)));
            }
            return Date.valueOf(date);
        }
        if (editor instanceof TextField field) {
            String text = field.getText() == null ? "" : field.getText().trim();
            if (text.isBlank()) {
                return null;
            }
            if (parameter.kind() == ParameterKind.INTEGER) {
                try {
                    return Integer.parseInt(text);
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Поле \"" + parameter.label() + "\" должно быть целым числом.");
                }
            }
            return text;
        }
        return null;
    }
}
