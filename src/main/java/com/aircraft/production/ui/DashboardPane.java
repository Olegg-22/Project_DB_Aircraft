package com.aircraft.production.ui;

import com.aircraft.production.db.Database;
import com.aircraft.production.db.DbErrors;
import com.aircraft.production.model.Role;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class DashboardPane extends BorderPane {
    private final Database database;
    private final Role role;
    private final GridPane metricGrid = new GridPane();
    private final Label statusLabel = UiUtil.hint("");
    private String lastError;

    public DashboardPane(Database database, Role role) {
        this.database = database;
        this.role = role;
        build();
        reload();
    }

    private void build() {
        Label title = new Label(title());
        title.getStyleClass().add("title");
        Label subtitle = UiUtil.hint(subtitle());

        Button refreshButton = new Button("Обновить");
        refreshButton.getStyleClass().add("secondary-button");
        refreshButton.setOnAction(event -> reload());

        HBox spacer = new HBox();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(12, title, spacer, refreshButton);

        metricGrid.setHgap(14);
        metricGrid.setVgap(14);

        VBox content = new VBox(14, header, subtitle, metricGrid, statusLabel);
        content.getStyleClass().add("content-pane");
        content.setPadding(new Insets(18));
        setCenter(content);
    }

    private void reload() {
        metricGrid.getChildren().clear();
        lastError = null;
        List<Metric> metrics = metrics();
        for (int i = 0; i < metrics.size(); i++) {
            Metric metric = metrics.get(i);
            metricGrid.add(metricCard(metric), i % 3, i / 3);
        }
        statusLabel.setText(lastError == null ? "Сводка обновлена" : lastError);
    }

    private VBox metricCard(Metric metric) {
        Label value = new Label(loadValue(metric));
        value.getStyleClass().add("metric-value");
        Label title = new Label(metric.title());
        title.getStyleClass().add("metric-title");
        Label description = UiUtil.hint(metric.description());
        description.setWrapText(true);

        VBox card = new VBox(8, value, title, description);
        card.getStyleClass().add("metric-card");
        card.setMinWidth(220);
        card.setPrefWidth(280);
        return card;
    }

    private String loadValue(Metric metric) {
        try {
            Object value = database.singleValue(metric.sql(), Map.of());
            return Objects.toString(value, "0");
        } catch (SQLException e) {
            lastError = DbErrors.userMessage(e);
            return "-";
        }
    }

    private String title() {
        return switch (role) {
            case EMPLOYER -> "Рабочее место работодателя";
            case TESTER -> "Рабочее место тестировщика";
            case MASTER -> "Рабочее место мастера";
        };
    }

    private String subtitle() {
        return switch (role) {
            case EMPLOYER -> "Кадры, участки, бригады и движение сотрудников.";
            case TESTER -> "Лаборатории, испытания, оборудование и участие испытателей.";
            case MASTER -> "Изделия, маршруты сборки, бригады и текущий производственный поток.";
        };
    }

    private List<Metric> metrics() {
        return switch (role) {
            case EMPLOYER -> List.of(
                    new Metric("Активные сотрудники", "Работают сейчас, без даты увольнения.", "SELECT COUNT(*) FROM employee WHERE dismissal_date IS NULL"),
                    new Metric("Цеха", "Производственные подразделения предприятия.", "SELECT COUNT(*) FROM workshop"),
                    new Metric("Участки", "Рабочие участки внутри цехов.", "SELECT COUNT(*) FROM section"),
                    new Metric("Бригады", "Бригады рабочих на участках.", "SELECT COUNT(*) FROM brigade"),
                    new Metric("Мастера", "Назначенные мастера участков.", "SELECT COUNT(*) FROM master"),
                    new Metric("Кадровые события", "Записи движения кадров.", "SELECT COUNT(*) FROM employee_event")
            );
            case TESTER -> List.of(
                    new Metric("Испытания в работе", "Запущенные испытания изделий.", "SELECT COUNT(*) FROM test WHERE status = 'in_progress'"),
                    new Metric("Ожидают испытаний", "Испытания, которые еще не начались.", "SELECT COUNT(*) FROM test WHERE status = 'pending'"),
                    new Metric("Не пройдены", "Испытания со статусом отказа.", "SELECT COUNT(*) FROM test WHERE status = 'failed'"),
                    new Metric("Лаборатории", "Лаборатории и полигоны.", "SELECT COUNT(*) FROM laboratory"),
                    new Metric("Оборудование", "Единицы испытательного оборудования.", "SELECT COUNT(*) FROM equipment"),
                    new Metric("На обслуживании", "Оборудование в обслуживании.", "SELECT COUNT(*) FROM equipment WHERE status = 'maintenance'")
            );
            case MASTER -> List.of(
                    new Metric("На сборке", "Изделия в текущей сборке.", "SELECT COUNT(*) FROM product WHERE status = 'in_assembly'"),
                    new Metric("На испытаниях", "Собранные изделия, переданные на испытания.", "SELECT COUNT(*) FROM product WHERE status = 'in_testing'"),
                    new Metric("Завершены", "Полностью завершенные изделия.", "SELECT COUNT(*) FROM product WHERE status = 'completed'"),
                    new Metric("Этапы в работе", "Активные операции сборки.", "SELECT COUNT(*) FROM assembly_progress WHERE status = 'in_progress'"),
                    new Metric("Виды изделий", "Модели и типы продукции.", "SELECT COUNT(*) FROM product_type"),
                    new Metric("Категории", "Категории выпускаемых изделий.", "SELECT COUNT(*) FROM product_category")
            );
        };
    }

    private record Metric(String title, String description, String sql) {
    }
}
