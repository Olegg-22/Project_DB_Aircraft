package com.aircraft.production.ui;

import com.aircraft.production.catalog.AppCatalog;
import com.aircraft.production.db.Database;
import com.aircraft.production.db.DbErrors;
import com.aircraft.production.model.LookupDef;
import com.aircraft.production.model.LookupOption;
import com.aircraft.production.model.QueryResult;
import com.aircraft.production.model.Role;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.TextArea;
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
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class QuickActionsPane extends BorderPane {
    private final Database database;
    private final Map<String, LookupDef> lookups;
    private final Role role;

    public QuickActionsPane(Database database, Map<String, LookupDef> lookups, Role role) {
        this.database = database;
        this.lookups = lookups;
        this.role = role;
        build();
    }

    private void build() {
        VBox content = new VBox(14);
        content.getStyleClass().add("content-pane");
        content.setPadding(new Insets(18));

        Label title = new Label(title());
        title.getStyleClass().add("title");
        Label subtitle = UiUtil.hint(subtitle());
        content.getChildren().addAll(title, subtitle, new Separator());

        switch (role) {
            case EMPLOYER -> content.getChildren().add(employerAction());
            case MASTER -> content.getChildren().add(masterAction());
            case TESTER -> content.getChildren().add(testerAction());
        }

        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.setPadding(new Insets(0));
        scrollPane.getStyleClass().add("action-scroll");
        setCenter(scrollPane);
    }

    private String title() {
        return switch (role) {
            case EMPLOYER -> "Частые действия работодателя";
            case MASTER -> "Частые действия мастера";
            case TESTER -> "Частые действия тестировщика";
        };
    }

    private String subtitle() {
        return switch (role) {
            case EMPLOYER -> "Оформление нового сотрудника одной формой: карточка, профиль и запись кадрового учета.";
            case MASTER -> "Запуск изделия в сборку: серийный номер, маршрут работ и бригады по этапам.";
            case TESTER -> "Планирование испытания: изделие, этап плана, испытатель и оборудование лаборатории.";
        };
    }

    private VBox employerAction() {
        VBox box = actionCard("Принять сотрудника", "Создает сотрудника, профиль по типу и событие приема в кадровом учете.");
        GridPane grid = UiUtil.formGrid();

        TextField lastName = new TextField();
        TextField firstName = new TextField();
        TextField middleName = new TextField();
        DatePicker birthDate = new DatePicker();
        DatePicker hireDate = new DatePicker(LocalDate.now());
        ComboBox<String> typeBox = enumBox(AppCatalog.EMPLOYEE_TYPES, "worker");
        ComboBox<LookupOption> workshopBox = lookupBox("workshop", true);
        TextArea notes = new TextArea();
        notes.setPrefRowCount(2);
        notes.setPromptText("Комментарий к приему");

        VBox subtypeBox = new VBox(8);
        Map<String, Node> subtypeEditors = new LinkedHashMap<>();
        typeBox.valueProperty().addListener((ignored, oldValue, newValue) -> buildEmployeeSubtype(subtypeBox, subtypeEditors, newValue));
        buildEmployeeSubtype(subtypeBox, subtypeEditors, typeBox.getValue());

        int row = 0;
        UiUtil.addFormRow(grid, row++, "Фамилия *", lastName);
        UiUtil.addFormRow(grid, row++, "Имя *", firstName);
        UiUtil.addFormRow(grid, row++, "Отчество", middleName);
        UiUtil.addFormRow(grid, row++, "Дата рождения *", birthDate);
        UiUtil.addFormRow(grid, row++, "Дата приема *", hireDate);
        UiUtil.addFormRow(grid, row++, "Тип сотрудника *", typeBox);
        UiUtil.addFormRow(grid, row++, "Цех *", workshopBox);
        UiUtil.addFormRow(grid, row++, "Профиль *", subtypeBox);
        UiUtil.addFormRow(grid, row, "Примечание", notes);

        Button save = primaryButton("Оформить прием");
        save.setOnAction(event -> {
            try {
                Map<String, Object> employee = new HashMap<>();
                employee.put("last_name", required(lastName, "Фамилия"));
                employee.put("first_name", required(firstName, "Имя"));
                employee.put("middle_name", optional(middleName));
                employee.put("birth_date", requiredDate(birthDate, "Дата рождения"));
                employee.put("hire_date", requiredDate(hireDate, "Дата приема"));
                employee.put("dismissal_date", null);
                employee.put("employee_type", typeBox.getValue());
                employee.put("workshop_id", requiredLookup(workshopBox, "Цех"));
                validateEmployeeDates(employee);

                Map<String, Object> subtype = employeeSubtypeValues(typeBox.getValue(), subtypeEditors);
                validateWorkerBrigade(employee, subtype);
                saveEmployeeHire(employee, subtype, optional(notes));
                clearEmployerForm(lastName, firstName, middleName, birthDate, hireDate, workshopBox, notes);
                UiUtil.info("Сотрудник принят", "Карточка сотрудника, профиль и запись кадрового учета созданы.");
            } catch (IllegalArgumentException e) {
                UiUtil.error("Проверьте данные", e.getMessage());
            } catch (SQLException e) {
                UiUtil.error("Не удалось оформить прием", DbErrors.userMessage(e));
            }
        });

        box.getChildren().addAll(grid, actionButtons(save));
        return box;
    }

    private void saveEmployeeHire(Map<String, Object> employee, Map<String, Object> subtype, String notes) throws SQLException {
        database.transaction(connection -> {
            QueryResult result = database.query(connection, """
                    INSERT INTO employee (last_name, first_name, middle_name, birth_date, hire_date,
                                          dismissal_date, employee_type, workshop_id)
                    VALUES (:last_name, :first_name, :middle_name, :birth_date, :hire_date,
                            :dismissal_date, CAST(:employee_type AS employee_type_enum), :workshop_id)
                    RETURNING employee_id
                    """, employee);
            Object employeeId = result.rows().getFirst().get("employee_id");
            subtype.put("employee_id", employeeId);
            insertSubtype(connection, Objects.toString(employee.get("employee_type")), subtype);

            Map<String, Object> event = new HashMap<>();
            event.put("employee_id", employeeId);
            event.put("event_date", employee.get("hire_date"));
            event.put("to_workshop_id", employee.get("workshop_id"));
            event.put("notes", notes == null ? "Прием сотрудника" : notes);
            database.update(connection, """
                    INSERT INTO employee_event (employee_id, event_type, event_date, to_workshop_id, notes)
                    VALUES (:employee_id, 'hire', :event_date, :to_workshop_id, :notes)
                    """, event);
            return null;
        });
    }

    private void insertSubtype(java.sql.Connection connection, String type, Map<String, Object> values) throws SQLException {
        if ("engineer".equals(type)) {
            database.update(connection, """
                    INSERT INTO engineer (employee_id, specialization, academic_degree)
                    VALUES (:employee_id, :specialization, :academic_degree)
                    """, values);
        } else if ("technologist".equals(type)) {
            database.update(connection, """
                    INSERT INTO technologist (employee_id, technology_area, certification_level)
                    VALUES (:employee_id, :technology_area, :certification_level)
                    """, values);
        } else if ("technician".equals(type)) {
            database.update(connection, """
                    INSERT INTO technician (employee_id, equipment_qualification, safety_clearance_level)
                    VALUES (:employee_id, :equipment_qualification, :safety_clearance_level)
                    """, values);
        } else {
            database.update(connection, """
                    INSERT INTO worker (employee_id, worker_specialty, grade, brigade_id)
                    VALUES (:employee_id, CAST(:worker_specialty AS worker_specialty_enum), :grade, :brigade_id)
                    """, values);
        }
    }

    private VBox masterAction() {
        VBox box = actionCard("Запустить изделие в сборку", "Создает изделие и этапы сборки по плану выбранного вида изделия.");
        GridPane grid = UiUtil.formGrid();

        ComboBox<LookupOption> productTypeBox = lookupBox("product_type", true);
        TextField serialNumber = new TextField();
        serialNumber.setPromptText("Например: SU35-0901");
        DatePicker startDate = new DatePicker(LocalDate.now());
        VBox stepsBox = new VBox(8);
        Map<Integer, ComboBox<LookupOption>> brigadeByStep = new LinkedHashMap<>();

        productTypeBox.valueProperty().addListener((ignored, oldValue, newValue) ->
                loadAssemblySteps(newValue == null ? null : newValue.id(), stepsBox, brigadeByStep));
        loadAssemblySteps(productTypeBox.getValue() == null ? null : productTypeBox.getValue().id(), stepsBox, brigadeByStep);

        int row = 0;
        UiUtil.addFormRow(grid, row++, "Вид изделия *", productTypeBox);
        UiUtil.addFormRow(grid, row++, "Серийный номер *", serialNumber);
        UiUtil.addFormRow(grid, row++, "Дата начала *", startDate);
        UiUtil.addFormRow(grid, row, "Бригады по этапам *", stepsBox);

        Button save = primaryButton("Запустить сборку");
        save.setOnAction(event -> {
            try {
                Object productTypeId = requiredLookup(productTypeBox, "Вид изделия");
                Date start = requiredDate(startDate, "Дата начала");
                String serial = required(serialNumber, "Серийный номер");
                if (brigadeByStep.isEmpty()) {
                    throw new IllegalArgumentException("Для выбранного вида изделия нет плана сборки. Сначала заполните таблицу 'План сборки'.");
                }
                for (ComboBox<LookupOption> brigadeBox : brigadeByStep.values()) {
                    if (brigadeBox.getValue() == null || brigadeBox.getValue().id() == null) {
                        throw new IllegalArgumentException("Выберите бригаду для каждого этапа сборки.");
                    }
                }
                saveAssemblyLaunch(productTypeId, serial, start, brigadeByStep);
                serialNumber.clear();
                UiUtil.info("Сборка запущена", "Изделие создано, первый этап переведен в работу, остальные этапы ожидают очереди.");
            } catch (IllegalArgumentException e) {
                UiUtil.error("Проверьте данные", e.getMessage());
            } catch (SQLException e) {
                UiUtil.error("Не удалось запустить сборку", DbErrors.userMessage(e));
            }
        });

        box.getChildren().addAll(grid, actionButtons(save));
        return box;
    }

    private void loadAssemblySteps(Object productTypeId, VBox stepsBox, Map<Integer, ComboBox<LookupOption>> brigadeByStep) {
        stepsBox.getChildren().clear();
        brigadeByStep.clear();
        if (productTypeId == null) {
            stepsBox.getChildren().add(UiUtil.hint("Выберите вид изделия."));
            return;
        }
        try {
            QueryResult steps = database.query("""
                    SELECT ap.plan_step_id,
                           ap.step_order,
                           wt.name AS work_name,
                           s.name AS section_name,
                           s.section_id
                    FROM assembly_plan ap
                    JOIN work_type wt ON wt.work_type_id = ap.work_type_id
                    JOIN section s ON s.section_id = ap.section_id
                    WHERE ap.product_type_id = :product_type_id
                    ORDER BY ap.step_order
                    """, Map.of("product_type_id", productTypeId));
            if (steps.rows().isEmpty()) {
                stepsBox.getChildren().add(UiUtil.hint("План сборки не найден. Сначала заполните таблицу 'План сборки'."));
                return;
            }
            for (Map<String, Object> step : steps.rows()) {
                int planStepId = ((Number) step.get("plan_step_id")).intValue();
                Object sectionId = step.get("section_id");
                ComboBox<LookupOption> brigadeBox = brigadeForSectionBox(sectionId);
                brigadeByStep.put(planStepId, brigadeBox);
                String caption = "Этап " + step.get("step_order") + ": " + step.get("work_name") + " / " + step.get("section_name");
                stepsBox.getChildren().add(actionRow(caption, brigadeBox));
            }
        } catch (SQLException e) {
            stepsBox.getChildren().add(UiUtil.hint(DbErrors.userMessage(e)));
        }
    }

    private void saveAssemblyLaunch(Object productTypeId, String serial, Date startDate, Map<Integer, ComboBox<LookupOption>> brigadeByStep) throws SQLException {
        database.transaction(connection -> {
            Map<String, Object> product = new HashMap<>();
            product.put("product_type_id", productTypeId);
            product.put("serial_number", serial);
            product.put("assembly_start_date", startDate);
            QueryResult inserted = database.query(connection, """
                    INSERT INTO product (product_type_id, serial_number, status, assembly_start_date)
                    VALUES (:product_type_id, :serial_number, 'in_assembly', :assembly_start_date)
                    RETURNING product_id
                    """, product);
            Object productId = inserted.rows().getFirst().get("product_id");

            boolean first = true;
            for (Map.Entry<Integer, ComboBox<LookupOption>> entry : brigadeByStep.entrySet()) {
                Map<String, Object> progress = new HashMap<>();
                progress.put("product_id", productId);
                progress.put("product_type_id", productTypeId);
                progress.put("plan_step_id", entry.getKey());
                progress.put("brigade_id", entry.getValue().getValue().id());
                progress.put("status", first ? "in_progress" : "pending");
                progress.put("start_date", first ? startDate : null);
                database.update(connection, """
                        INSERT INTO assembly_progress (product_id, product_type_id, plan_step_id, brigade_id, status, start_date)
                        VALUES (:product_id, :product_type_id, :plan_step_id, :brigade_id,
                                CAST(:status AS assembly_step_status_enum), :start_date)
                        """, progress);
                first = false;
            }
            return null;
        });
    }

    private VBox testerAction() {
        VBox box = actionCard("Запланировать испытание", "Создает испытание по плану и сразу назначает испытателя и оборудование.");
        GridPane grid = UiUtil.formGrid();

        ComboBox<LookupOption> productBox = lookupBox("product", true);
        ComboBox<LookupOption> planBox = new ComboBox<>();
        ComboBox<LookupOption> testerBox = lookupBox("tester", false);
        ComboBox<LookupOption> equipmentBox = new ComboBox<>();
        TextArea notes = new TextArea();
        notes.setPrefRowCount(2);
        notes.setPromptText("Комментарий к испытанию");

        productBox.valueProperty().addListener((ignored, oldValue, newValue) ->
                loadTestPlans(newValue == null ? null : newValue.id(), planBox, equipmentBox));
        planBox.valueProperty().addListener((ignored, oldValue, newValue) ->
                loadEquipmentForPlan(newValue == null ? null : newValue.id(), equipmentBox));
        loadTestPlans(productBox.getValue() == null ? null : productBox.getValue().id(), planBox, equipmentBox);

        int row = 0;
        UiUtil.addFormRow(grid, row++, "Изделие *", productBox);
        UiUtil.addFormRow(grid, row++, "Этап испытаний *", planBox);
        UiUtil.addFormRow(grid, row++, "Испытатель", testerBox);
        UiUtil.addFormRow(grid, row++, "Оборудование", equipmentBox);
        UiUtil.addFormRow(grid, row, "Примечание", notes);

        Button save = primaryButton("Запланировать испытание");
        save.setOnAction(event -> {
            try {
                Object productId = requiredLookup(productBox, "Изделие");
                Object planTestId = requiredLookup(planBox, "Этап испытаний");
                saveTestPlan(productId, planTestId,
                        testerBox.getValue() == null ? null : testerBox.getValue().id(),
                        equipmentBox.getValue() == null ? null : equipmentBox.getValue().id(),
                        optional(notes));
                UiUtil.info("Испытание запланировано", "Испытание создано со статусом 'Ожидает'. Его можно запустить после завершения сборки.");
            } catch (IllegalArgumentException e) {
                UiUtil.error("Проверьте данные", e.getMessage());
            } catch (SQLException e) {
                UiUtil.error("Не удалось запланировать испытание", DbErrors.userMessage(e));
            }
        });

        box.getChildren().addAll(grid, actionButtons(save));
        return box;
    }

    private void loadTestPlans(Object productId, ComboBox<LookupOption> planBox, ComboBox<LookupOption> equipmentBox) {
        planBox.getItems().clear();
        equipmentBox.getItems().clear();
        if (productId == null) {
            return;
        }
        try {
            QueryResult plans = database.query("""
                    SELECT tp.plan_test_id AS id,
                           'Этап ' || tp.step_order || ': ' || tt.name || ' / ' || l.name AS label
                    FROM product p
                    JOIN test_plan tp ON tp.product_type_id = p.product_type_id
                    JOIN test_type tt ON tt.test_type_id = tp.test_type_id
                    JOIN laboratory l ON l.laboratory_id = tp.laboratory_id
                    WHERE p.product_id = :product_id
                    ORDER BY tp.step_order
                    """, Map.of("product_id", productId));
            for (Map<String, Object> row : plans.rows()) {
                planBox.getItems().add(new LookupOption(row.get("id"), Objects.toString(row.get("label"), "")));
            }
            planBox.getSelectionModel().selectFirst();
        } catch (SQLException e) {
            UiUtil.error("Не удалось загрузить план испытаний", DbErrors.userMessage(e));
        }
    }

    private void loadEquipmentForPlan(Object planTestId, ComboBox<LookupOption> equipmentBox) {
        equipmentBox.getItems().clear();
        equipmentBox.getItems().add(LookupOption.EMPTY);
        if (planTestId == null) {
            equipmentBox.getSelectionModel().selectFirst();
            return;
        }
        try {
            QueryResult equipment = database.query("""
                    SELECT e.equipment_id AS id,
                           e.name || ' / ' || e.equipment_type AS label
                    FROM test_plan tp
                    JOIN equipment e ON e.laboratory_id = tp.laboratory_id
                    WHERE tp.plan_test_id = :plan_test_id
                      AND e.status = 'operational'
                    ORDER BY e.name
                    """, Map.of("plan_test_id", planTestId));
            for (Map<String, Object> row : equipment.rows()) {
                equipmentBox.getItems().add(new LookupOption(row.get("id"), Objects.toString(row.get("label"), "")));
            }
            equipmentBox.getSelectionModel().selectFirst();
        } catch (SQLException e) {
            UiUtil.error("Не удалось загрузить оборудование", DbErrors.userMessage(e));
        }
    }

    private void saveTestPlan(Object productId, Object planTestId, Object testerId, Object equipmentId, String notes) throws SQLException {
        database.transaction(connection -> {
            Object productTypeId = database.query(connection,
                    "SELECT product_type_id FROM product WHERE product_id = :product_id",
                    Map.of("product_id", productId)).rows().getFirst().get("product_type_id");

            Map<String, Object> test = new HashMap<>();
            test.put("product_id", productId);
            test.put("product_type_id", productTypeId);
            test.put("plan_test_id", planTestId);
            QueryResult inserted = database.query(connection, """
                    INSERT INTO test (product_id, product_type_id, plan_test_id, status)
                    VALUES (:product_id, :product_type_id, :plan_test_id, 'pending')
                    RETURNING test_id
                    """, test);
            Object testId = inserted.rows().getFirst().get("test_id");
            if (testerId != null) {
                database.update(connection, """
                        INSERT INTO test_tester (test_id, tester_id)
                        VALUES (:test_id, :tester_id)
                        """, Map.of("test_id", testId, "tester_id", testerId));
            }
            if (equipmentId != null) {
                database.update(connection, """
                        INSERT INTO test_equipment (test_id, equipment_id)
                        VALUES (:test_id, :equipment_id)
                        """, Map.of("test_id", testId, "equipment_id", equipmentId));
            }
            return null;
        });
    }

    private void buildEmployeeSubtype(VBox box, Map<String, Node> editors, String type) {
        box.getChildren().clear();
        editors.clear();
        GridPane grid = UiUtil.formGrid();
        int row = 0;
        if ("engineer".equals(type)) {
            TextField specialization = new TextField();
            TextField degree = new TextField();
            editors.put("specialization", specialization);
            editors.put("academic_degree", degree);
            UiUtil.addFormRow(grid, row++, "Специализация *", specialization);
            UiUtil.addFormRow(grid, row, "Ученая степень", degree);
        } else if ("technologist".equals(type)) {
            TextField area = new TextField();
            TextField level = new TextField();
            editors.put("technology_area", area);
            editors.put("certification_level", level);
            UiUtil.addFormRow(grid, row++, "Область технологии *", area);
            UiUtil.addFormRow(grid, row, "Сертификация *", level);
        } else if ("technician".equals(type)) {
            TextField qualification = new TextField();
            TextField clearance = new TextField();
            clearance.setPromptText("1-5");
            editors.put("equipment_qualification", qualification);
            editors.put("safety_clearance_level", clearance);
            UiUtil.addFormRow(grid, row++, "Квалификация *", qualification);
            UiUtil.addFormRow(grid, row, "Допуск 1-5 *", clearance);
        } else {
            ComboBox<String> specialty = enumBox(AppCatalog.WORKER_SPECIALTIES, "assembler");
            TextField grade = new TextField();
            grade.setPromptText("1-6");
            ComboBox<LookupOption> brigade = lookupBox("brigade", false);
            editors.put("worker_specialty", specialty);
            editors.put("grade", grade);
            editors.put("brigade_id", brigade);
            UiUtil.addFormRow(grid, row++, "Специальность *", specialty);
            UiUtil.addFormRow(grid, row++, "Разряд 1-6 *", grade);
            UiUtil.addFormRow(grid, row, "Бригада", brigade);
        }
        box.getChildren().add(grid);
    }

    private Map<String, Object> employeeSubtypeValues(String type, Map<String, Node> editors) {
        Map<String, Object> values = new HashMap<>();
        if ("engineer".equals(type)) {
            values.put("specialization", required((TextField) editors.get("specialization"), "Специализация"));
            values.put("academic_degree", optional((TextField) editors.get("academic_degree")));
        } else if ("technologist".equals(type)) {
            values.put("technology_area", required((TextField) editors.get("technology_area"), "Область технологии"));
            values.put("certification_level", required((TextField) editors.get("certification_level"), "Сертификация"));
        } else if ("technician".equals(type)) {
            values.put("equipment_qualification", required((TextField) editors.get("equipment_qualification"), "Квалификация"));
            int clearance = requiredInt((TextField) editors.get("safety_clearance_level"), "Допуск техника");
            if (clearance < 1 || clearance > 5) {
                throw new IllegalArgumentException("Допуск техника должен быть от 1 до 5.");
            }
            values.put("safety_clearance_level", clearance);
        } else {
            values.put("worker_specialty", ((ComboBox<?>) editors.get("worker_specialty")).getValue());
            int grade = requiredInt((TextField) editors.get("grade"), "Разряд");
            if (grade < 1 || grade > 6) {
                throw new IllegalArgumentException("Разряд рабочего должен быть от 1 до 6.");
            }
            values.put("grade", grade);
            ComboBox<LookupOption> brigade = castLookupBox(editors.get("brigade_id"));
            values.put("brigade_id", brigade.getValue() == null ? null : brigade.getValue().id());
        }
        return values;
    }

    private VBox actionCard(String title, String description) {
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("action-title");
        Label descriptionLabel = UiUtil.hint(description);
        descriptionLabel.setWrapText(true);
        VBox box = new VBox(12, titleLabel, descriptionLabel);
        box.getStyleClass().add("action-card");
        return box;
    }

    private HBox actionRow(String caption, Node control) {
        Label label = new Label(caption);
        label.setWrapText(true);
        label.getStyleClass().add("form-label");
        HBox.setHgrow(label, Priority.ALWAYS);
        if (control instanceof javafx.scene.control.Control c) {
            c.setMinWidth(260);
            c.setMaxWidth(Double.MAX_VALUE);
        }
        HBox row = new HBox(12, label, control);
        row.getStyleClass().add("action-row");
        return row;
    }

    private HBox actionButtons(Button button) {
        HBox spacer = new HBox();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return new HBox(10, spacer, button);
    }

    private Button primaryButton(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("primary-button");
        return button;
    }

    private ComboBox<LookupOption> lookupBox(String lookupKey, boolean required) {
        ComboBox<LookupOption> box = new ComboBox<>();
        box.setMaxWidth(Double.MAX_VALUE);
        try {
            if (!required) {
                box.getItems().add(LookupOption.EMPTY);
            }
            box.getItems().addAll(database.lookup(lookups.get(lookupKey).sql()));
            box.getSelectionModel().selectFirst();
        } catch (SQLException e) {
            UiUtil.error("Не удалось загрузить справочник", DbErrors.userMessage(e));
        }
        return box;
    }

    private ComboBox<LookupOption> brigadeForSectionBox(Object sectionId) throws SQLException {
        ComboBox<LookupOption> box = new ComboBox<>();
        box.setMaxWidth(Double.MAX_VALUE);
        QueryResult result = database.query("""
                SELECT brigade_id AS id, name AS label
                FROM brigade
                WHERE section_id = :section_id
                ORDER BY name
                """, Map.of("section_id", sectionId));
        for (Map<String, Object> row : result.rows()) {
            box.getItems().add(new LookupOption(row.get("id"), Objects.toString(row.get("label"), "")));
        }
        box.getSelectionModel().selectFirst();
        return box;
    }

    private ComboBox<String> enumBox(String[] values, String selected) {
        ComboBox<String> box = new ComboBox<>(FXCollections.observableArrayList(values));
        box.setConverter(ReadableValues.enumConverter());
        box.setMaxWidth(Double.MAX_VALUE);
        box.setValue(selected);
        return box;
    }

    private Object requiredLookup(ComboBox<LookupOption> box, String label) {
        LookupOption selected = box.getValue();
        if (selected == null || selected.id() == null) {
            throw new IllegalArgumentException("Заполните поле \"" + label + "\".");
        }
        return selected.id();
    }

    private Date requiredDate(DatePicker picker, String label) {
        if (picker.getValue() == null) {
            throw new IllegalArgumentException("Заполните поле \"" + label + "\".");
        }
        return Date.valueOf(picker.getValue());
    }

    private String required(TextField field, String label) {
        String text = optional(field);
        if (text == null) {
            throw new IllegalArgumentException("Заполните поле \"" + label + "\".");
        }
        return text;
    }

    private String optional(TextField field) {
        String text = field.getText() == null ? "" : field.getText().trim();
        return text.isBlank() ? null : text;
    }

    private String optional(TextArea area) {
        String text = area.getText() == null ? "" : area.getText().trim();
        return text.isBlank() ? null : text;
    }

    private int requiredInt(TextField field, String label) {
        String text = required(field, label);
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Поле \"" + label + "\" должно быть целым числом.");
        }
    }

    private void validateEmployeeDates(Map<String, Object> employee) {
        LocalDate birth = ((Date) employee.get("birth_date")).toLocalDate();
        LocalDate hire = ((Date) employee.get("hire_date")).toLocalDate();
        if (!hire.isAfter(birth)) {
            throw new IllegalArgumentException("Дата приема должна быть позже даты рождения.");
        }
    }

    private void validateWorkerBrigade(Map<String, Object> employee, Map<String, Object> subtype) throws SQLException {
        if (!"worker".equals(employee.get("employee_type")) || subtype.get("brigade_id") == null) {
            return;
        }
        QueryResult result = database.query("""
                SELECT EXISTS (
                    SELECT 1
                    FROM brigade b
                    JOIN section s ON s.section_id = b.section_id
                    WHERE b.brigade_id = :brigade_id
                      AND s.workshop_id = :workshop_id
                ) AS ok
                """, Map.of("brigade_id", subtype.get("brigade_id"), "workshop_id", employee.get("workshop_id")));
        Object ok = result.rows().getFirst().get("ok");
        if (!(ok instanceof Boolean bool) || !bool) {
            throw new IllegalArgumentException("Бригада должна относиться к выбранному цеху сотрудника.");
        }
    }

    private void clearEmployerForm(TextField lastName, TextField firstName, TextField middleName,
                                   DatePicker birthDate, DatePicker hireDate, ComboBox<LookupOption> workshopBox,
                                   TextArea notes) {
        lastName.clear();
        firstName.clear();
        middleName.clear();
        birthDate.setValue(null);
        hireDate.setValue(LocalDate.now());
        workshopBox.getSelectionModel().selectFirst();
        notes.clear();
    }

    @SuppressWarnings("unchecked")
    private ComboBox<LookupOption> castLookupBox(Node node) {
        return (ComboBox<LookupOption>) node;
    }
}
