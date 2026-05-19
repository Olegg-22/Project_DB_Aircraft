package com.aircraft.production.ui;

import com.aircraft.production.catalog.AppCatalog;
import com.aircraft.production.db.Database;
import com.aircraft.production.db.DbErrors;
import com.aircraft.production.model.LookupDef;
import com.aircraft.production.model.QueryDefinition;
import com.aircraft.production.model.Role;
import com.aircraft.production.model.TableConfig;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

public final class MainWindow extends BorderPane {
    private final Database database;
    private final Map<String, LookupDef> lookups;
    private final List<QueryDefinition> queries;
    private final List<TableConfig> tables;

    private final ComboBox<Role> roleBox = new ComboBox<>();
    private final TabPane tabs = new TabPane();
    private boolean startupConnectionNotified;

    public MainWindow(Database database) {
        this.database = database;
        this.lookups = AppCatalog.lookups();
        this.queries = AppCatalog.queries();
        this.tables = AppCatalog.tables();
        tabs.getStyleClass().add("main-tabs");

        buildTopBar();
        buildTabs(Role.EMPLOYER);
        setCenter(tabs);
        checkConnectionAsync();
    }

    private void buildTopBar() {
        Label title = new Label("Авиастроительное предприятие");
        title.getStyleClass().add("app-title");
        Label subtitle = new Label("Производство, испытания и кадры в едином рабочем контуре");
        subtitle.getStyleClass().add("app-subtitle");
        VBox brand = new VBox(2, title, subtitle);

        Label roleLabel = new Label("Рабочее место");
        roleLabel.getStyleClass().add("role-label");
        roleBox.setItems(FXCollections.observableArrayList(Role.values()));
        roleBox.setValue(Role.EMPLOYER);
        roleBox.getStyleClass().add("role-box");
        roleBox.valueProperty().addListener((ignored, oldRole, newRole) -> buildTabs(newRole));

        HBox spacer = new HBox();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox bar = new HBox(14, brand, spacer, roleLabel, roleBox);
        bar.getStyleClass().add("top-bar");
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(14, 18, 14, 18));
        setTop(bar);
    }

    private void buildTabs(Role role) {
        tabs.getTabs().clear();
        DashboardPane dashboardPane = new DashboardPane(database, role);
        QuickActionsPane actionsPane = new QuickActionsPane(database, lookups, role);
        QueryPane queryPane = new QueryPane(database, lookups, queries.stream()
                .filter(query -> query.availableFor(role))
                .toList());
        TableEditorPane tablePane = new TableEditorPane(database, lookups, tables.stream()
                .filter(table -> table.availableFor(role))
                .toList());

        Tab dashboardTab = new Tab("Сводка", dashboardPane);
        dashboardTab.setClosable(false);
        Tab actionsTab = new Tab("Действия", actionsPane);
        actionsTab.setClosable(false);
        Tab queryTab = new Tab("Запросы", queryPane);
        queryTab.setClosable(false);
        Tab tableTab = new Tab("Таблицы", tablePane);
        tableTab.setClosable(false);
        tabs.getTabs().addAll(dashboardTab, actionsTab, queryTab, tableTab);
    }

    private void checkConnectionAsync() {
        Thread thread = new Thread(() -> {
            try {
                database.testConnection();
                Platform.runLater(() -> {
                    if (!startupConnectionNotified) {
                        startupConnectionNotified = true;
                        UiUtil.info("База данных подключена", "Подключение установлено. Можно работать с данными предприятия.");
                    }
                });
            } catch (SQLException e) {
                Platform.runLater(() -> {
                    UiUtil.error("Нет подключения к БД", DbErrors.userMessage(e));
                });
            }
        }, "db-connection-check");
        thread.setDaemon(true);
        thread.start();
    }
}
