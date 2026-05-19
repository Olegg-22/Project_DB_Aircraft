package com.aircraft.production.catalog;

import com.aircraft.production.model.ColumnConfig;
import com.aircraft.production.model.ColumnKind;
import com.aircraft.production.model.LookupDef;
import com.aircraft.production.model.ParameterConfig;
import com.aircraft.production.model.QueryDefinition;
import com.aircraft.production.model.Role;
import com.aircraft.production.model.TableConfig;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class AppCatalog {
    private AppCatalog() {
    }

    public static final String[] EMPLOYEE_TYPES = {"engineer", "technologist", "technician", "worker"};
    public static final String[] WORKER_SPECIALTIES = {"assembler", "turner", "locksmith", "welder", "other"};
    public static final String[] PRODUCT_STATUSES = {"in_assembly", "in_testing", "completed"};
    public static final String[] ASSEMBLY_STEP_STATUSES = {"pending", "in_progress", "completed"};
    public static final String[] LAB_TYPES = {"laboratory", "polygon"};
    public static final String[] EQUIPMENT_STATUSES = {"operational", "maintenance", "decommissioned"};
    public static final String[] TEST_STATUSES = {"pending", "in_progress", "passed", "failed"};
    public static final String[] EMPLOYEE_EVENT_TYPES = {"hire", "dismiss", "transfer", "promotion", "brigade_change"};
    public static final String[] ATTRIBUTE_TYPES = {"integer", "decimal", "text"};

    public static Map<String, LookupDef> lookups() {
        Map<String, LookupDef> lookups = new LinkedHashMap<>();
        lookups.put("workshop", new LookupDef("workshop", """
                SELECT workshop_id AS id, name AS label
                FROM workshop
                ORDER BY name
                """));
        lookups.put("section", new LookupDef("section", """
                SELECT s.section_id AS id, w.name || ' / ' || s.name AS label
                FROM section s
                JOIN workshop w ON w.workshop_id = s.workshop_id
                ORDER BY w.name, s.name
                """));
        lookups.put("employee", new LookupDef("employee", """
                SELECT e.employee_id AS id,
                       e.last_name || ' ' || e.first_name || COALESCE(' ' || e.middle_name, '')
                       || ' / ' || CASE e.employee_type::text
                           WHEN 'engineer' THEN 'инженер'
                           WHEN 'technologist' THEN 'технолог'
                           WHEN 'technician' THEN 'техник'
                           WHEN 'worker' THEN 'рабочий'
                           ELSE e.employee_type::text
                       END AS label
                FROM employee e
                ORDER BY e.last_name, e.first_name, e.middle_name
                """));
        lookups.put("employee_itr", new LookupDef("employee_itr", """
                SELECT e.employee_id AS id,
                       e.last_name || ' ' || e.first_name || COALESCE(' ' || e.middle_name, '')
                       || ' / ' || CASE e.employee_type::text
                           WHEN 'engineer' THEN 'инженер'
                           WHEN 'technologist' THEN 'технолог'
                           WHEN 'technician' THEN 'техник'
                           ELSE e.employee_type::text
                       END AS label
                FROM employee e
                WHERE e.employee_type IN ('engineer', 'technologist', 'technician')
                ORDER BY e.last_name, e.first_name, e.middle_name
                """));
        lookups.put("employee_worker", new LookupDef("employee_worker", """
                SELECT e.employee_id AS id,
                       e.last_name || ' ' || e.first_name || COALESCE(' ' || e.middle_name, '')
                       || ' / ' || CASE w.worker_specialty::text
                           WHEN 'assembler' THEN 'сборщик'
                           WHEN 'turner' THEN 'токарь'
                           WHEN 'locksmith' THEN 'слесарь'
                           WHEN 'welder' THEN 'сварщик'
                           WHEN 'other' THEN 'другая'
                           ELSE w.worker_specialty::text
                       END AS label
                FROM worker w
                JOIN employee e ON e.employee_id = w.employee_id
                ORDER BY e.last_name, e.first_name, e.middle_name
                """));
        lookups.put("tester", new LookupDef("tester", """
                SELECT tr.tester_id AS id,
                       e.last_name || ' ' || e.first_name || COALESCE(' ' || e.middle_name, '') || ' / ' || tr.qualification AS label
                FROM tester tr
                JOIN employee e ON e.employee_id = tr.employee_id
                ORDER BY e.last_name, e.first_name, e.middle_name
                """));
        lookups.put("brigade", new LookupDef("brigade", """
                SELECT b.brigade_id AS id, s.name || ' / ' || b.name AS label
                FROM brigade b
                JOIN section s ON s.section_id = b.section_id
                ORDER BY s.name, b.name
                """));
        lookups.put("product_general_category", new LookupDef("product_general_category", """
                SELECT general_category_id AS id, name AS label
                FROM product_general_category
                ORDER BY name
                """));
        lookups.put("product_category", new LookupDef("product_category", """
                SELECT pc.category_id AS id, pgc.name || ' / ' || pc.name AS label
                FROM product_category pc
                JOIN product_general_category pgc ON pgc.general_category_id = pc.general_category_id
                ORDER BY pgc.name, pc.name
                """));
        lookups.put("category_attribute", new LookupDef("category_attribute", """
                SELECT ca.attribute_id AS id, pc.name || ' / ' || ca.attribute_name AS label
                FROM category_attribute ca
                JOIN product_category pc ON pc.category_id = ca.category_id
                ORDER BY pc.name, ca.attribute_name
                """));
        lookups.put("product_type", new LookupDef("product_type", """
                SELECT pt.product_type_id AS id, pt.name || ' / ' || pc.name AS label
                FROM product_type pt
                JOIN product_category pc ON pc.category_id = pt.category_id
                ORDER BY pc.name, pt.name
                """));
        lookups.put("product", new LookupDef("product", """
                SELECT p.product_id AS id,
                       p.serial_number || ' / ' || pt.name || ' / ' || CASE p.status::text
                           WHEN 'in_assembly' THEN 'на сборке'
                           WHEN 'in_testing' THEN 'на испытаниях'
                           WHEN 'completed' THEN 'завершено'
                           ELSE p.status::text
                       END AS label
                FROM product p
                JOIN product_type pt ON pt.product_type_id = p.product_type_id
                ORDER BY p.serial_number
                """));
        lookups.put("work_type", new LookupDef("work_type", """
                SELECT work_type_id AS id, name AS label
                FROM work_type
                ORDER BY name
                """));
        lookups.put("assembly_plan", new LookupDef("assembly_plan", """
                SELECT ap.plan_step_id AS id,
                       pt.name || ' / этап ' || ap.step_order || ' / ' || wt.name || ' / ' || s.name AS label
                FROM assembly_plan ap
                JOIN product_type pt ON pt.product_type_id = ap.product_type_id
                JOIN work_type wt ON wt.work_type_id = ap.work_type_id
                JOIN section s ON s.section_id = ap.section_id
                ORDER BY pt.name, ap.step_order
                """));
        lookups.put("laboratory", new LookupDef("laboratory", """
                SELECT laboratory_id AS id,
                       name || ' / ' || CASE lab_type::text
                           WHEN 'laboratory' THEN 'лаборатория'
                           WHEN 'polygon' THEN 'полигон'
                           ELSE lab_type::text
                       END AS label
                FROM laboratory
                ORDER BY name
                """));
        lookups.put("equipment", new LookupDef("equipment", """
                SELECT e.equipment_id AS id,
                       l.name || ' / ' || e.name || ' / ' || CASE e.status::text
                           WHEN 'operational' THEN 'в работе'
                           WHEN 'maintenance' THEN 'обслуживание'
                           WHEN 'decommissioned' THEN 'списано'
                           ELSE e.status::text
                       END AS label
                FROM equipment e
                JOIN laboratory l ON l.laboratory_id = e.laboratory_id
                ORDER BY l.name, e.name
                """));
        lookups.put("test_type", new LookupDef("test_type", """
                SELECT test_type_id AS id, name AS label
                FROM test_type
                ORDER BY name
                """));
        lookups.put("test_plan", new LookupDef("test_plan", """
                SELECT tp.plan_test_id AS id,
                       pt.name || ' / этап ' || tp.step_order || ' / ' || tt.name || ' / ' || l.name AS label
                FROM test_plan tp
                JOIN product_type pt ON pt.product_type_id = tp.product_type_id
                JOIN test_type tt ON tt.test_type_id = tp.test_type_id
                JOIN laboratory l ON l.laboratory_id = tp.laboratory_id
                ORDER BY pt.name, tp.step_order
                """));
        lookups.put("test", new LookupDef("test", """
                SELECT t.test_id AS id,
                       p.serial_number || ' / ' || tt.name || ' / ' || CASE t.status::text
                           WHEN 'pending' THEN 'ожидает'
                           WHEN 'in_progress' THEN 'в работе'
                           WHEN 'passed' THEN 'пройдено'
                           WHEN 'failed' THEN 'не пройдено'
                           ELSE t.status::text
                       END AS label
                FROM test t
                JOIN product p ON p.product_id = t.product_id
                JOIN test_plan tp ON tp.plan_test_id = t.plan_test_id
                JOIN test_type tt ON tt.test_type_id = tp.test_type_id
                ORDER BY p.serial_number, tp.step_order
                """));
        return lookups;
    }

    public static List<TableConfig> tables() {
        Role[] employer = {Role.EMPLOYER};
        Role[] tester = {Role.TESTER};
        Role[] master = {Role.MASTER};
        Role[] employerMaster = {Role.EMPLOYER, Role.MASTER};
        Role[] all = {Role.EMPLOYER, Role.TESTER, Role.MASTER};

        return List.of(
                new TableConfig("workshop", "Цеха", "Цеха предприятия и их начальники.", employerMaster, List.of(
                        id("workshop_id", "ID цеха"),
                        text("name", "Название").required(),
                        fk("head_id", "Начальник", "employee_itr", employeeDisplay())
                ), "name"),
                new TableConfig("section", "Участки", "Участки внутри цехов и начальники участков.", employerMaster, List.of(
                        id("section_id", "ID участка"),
                        fk("workshop_id", "Цех", "workshop", workshopDisplay()).required(),
                        text("name", "Название").required(),
                        fk("head_id", "Начальник", "employee_itr", employeeDisplay())
                ), "workshop_id, name"),
                new TableConfig("employee", "Работники", "Основная карточка сотрудника. Добавление идет вместе с профильной записью подтипа.", employer, List.of(
                        id("employee_id", "ID сотрудника"),
                        text("last_name", "Фамилия").required(),
                        text("first_name", "Имя").required(),
                        text("middle_name", "Отчество"),
                        date("birth_date", "Дата рождения").required(),
                        date("hire_date", "Дата приема").required(),
                        date("dismissal_date", "Дата увольнения"),
                        enumColumn("employee_type", "Тип", EMPLOYEE_TYPES).required(),
                        fk("workshop_id", "Цех", "workshop", workshopDisplay()).required()
                ), "last_name, first_name"),
                new TableConfig("engineer", "Инженеры", "Профильные данные инженеров.", employer, List.of(
                        fkPk("employee_id", "Сотрудник", "employee", employeeDisplay()).required(),
                        text("specialization", "Специализация").required(),
                        text("academic_degree", "Ученая степень")
                ), "employee_id"),
                new TableConfig("technologist", "Технологи", "Профильные данные технологов.", employer, List.of(
                        fkPk("employee_id", "Сотрудник", "employee", employeeDisplay()).required(),
                        text("technology_area", "Область технологии").required(),
                        text("certification_level", "Уровень сертификации").required()
                ), "employee_id"),
                new TableConfig("technician", "Техники", "Профильные данные техников.", employer, List.of(
                        fkPk("employee_id", "Сотрудник", "employee", employeeDisplay()).required(),
                        text("equipment_qualification", "Квалификация по оборудованию").required(),
                        integer("safety_clearance_level", "Допуск 1-5").required()
                ), "employee_id"),
                new TableConfig("brigade", "Бригады", "Бригады рабочих на участках.", employerMaster, List.of(
                        id("brigade_id", "ID бригады"),
                        text("name", "Название").required(),
                        fk("section_id", "Участок", "section", sectionDisplay()).required(),
                        fk("foreman_id", "Бригадир", "employee_worker", workerDisplay())
                ), "section_id, name"),
                new TableConfig("worker", "Рабочие", "Профильные данные рабочих.", employer, List.of(
                        fkPk("employee_id", "Сотрудник", "employee", employeeDisplay()).required(),
                        enumColumn("worker_specialty", "Специальность", WORKER_SPECIALTIES).required(),
                        integer("grade", "Разряд 1-6").required(),
                        fk("brigade_id", "Бригада", "brigade", brigadeDisplay())
                ), "employee_id"),
                new TableConfig("master", "Мастера", "Мастера, закрепленные за участками.", employer, List.of(
                        id("master_id", "ID мастера"),
                        fk("employee_id", "Сотрудник ИТР", "employee_itr", employeeDisplay()).required(),
                        fk("section_id", "Участок", "section", sectionDisplay()).required()
                ), "section_id, employee_id"),
                new TableConfig("tester", "Испытатели", "Сотрудники, участвующие в испытаниях.", new Role[]{Role.EMPLOYER, Role.TESTER}, List.of(
                        id("tester_id", "ID испытателя"),
                        fk("employee_id", "Сотрудник", "employee", employeeDisplay()).required(),
                        text("qualification", "Квалификация").required(),
                        integer("clearance_level", "Допуск 1-5").required()
                ), "employee_id"),
                new TableConfig("employee_event", "Учет кадров", "События движения кадров.", employer, List.of(
                        id("event_id", "ID события"),
                        fk("employee_id", "Сотрудник", "employee", employeeDisplay()).required(),
                        enumColumn("event_type", "Тип события", EMPLOYEE_EVENT_TYPES).required(),
                        date("event_date", "Дата события").required(),
                        fk("from_workshop_id", "Из цеха", "workshop", workshopDisplay()),
                        fk("to_workshop_id", "В цех", "workshop", workshopDisplay()),
                        fk("from_section_id", "С участка", "section", sectionDisplay()),
                        fk("to_section_id", "На участок", "section", sectionDisplay()),
                        textarea("notes", "Примечание")
                ), "event_date DESC, event_id DESC"),

                new TableConfig("product_general_category", "Общие категории изделий", "Например: самолеты, ракеты, вертолеты.", master, List.of(
                        id("general_category_id", "ID категории"),
                        text("name", "Название").required()
                ), "name"),
                new TableConfig("product_category", "Категории изделий", "Конкретные категории внутри общей категории.", master, List.of(
                        id("category_id", "ID категории"),
                        fk("general_category_id", "Общая категория", "product_general_category", generalCategoryDisplay()).required(),
                        text("name", "Название").required()
                ), "name"),
                new TableConfig("category_attribute", "Атрибуты категорий", "Специфические атрибуты категории изделия.", master, List.of(
                        id("attribute_id", "ID атрибута"),
                        fk("category_id", "Категория", "product_category", categoryDisplay()).required(),
                        text("attribute_name", "Атрибут").required(),
                        enumColumn("attribute_type", "Тип значения", ATTRIBUTE_TYPES).required(),
                        bool("is_required", "Обязательный").required()
                ), "category_id, attribute_name"),
                new TableConfig("product_type", "Виды изделий", "Модели и виды изделий, собираемые цехами.", master, List.of(
                        id("product_type_id", "ID вида"),
                        fk("category_id", "Категория", "product_category", categoryDisplay()).required(),
                        text("name", "Название").required(),
                        fk("workshop_id", "Цех сборки", "workshop", workshopDisplay()).required()
                ), "name"),
                new TableConfig("product_type_attribute_value", "Значения атрибутов видов", "Значения специфических атрибутов конкретного вида изделия.", master, List.of(
                        fkPk("product_type_id", "Вид изделия", "product_type", productTypeDisplay()).required(),
                        fkPk("attribute_id", "Атрибут", "category_attribute", attributeNameDisplay()).required(),
                        text("value_text", "Значение").required()
                ), "product_type_id, attribute_id"),
                new TableConfig("product", "Изделия", "Экземпляры изделий с серийными номерами и статусом.", master, List.of(
                        id("product_id", "ID изделия"),
                        fk("product_type_id", "Вид изделия", "product_type", productTypeDisplay()).required(),
                        text("serial_number", "Серийный номер").required(),
                        enumColumn("status", "Статус", PRODUCT_STATUSES).required(),
                        date("assembly_start_date", "Начало сборки").required(),
                        date("assembly_end_date", "Окончание сборки")
                ), "serial_number"),
                new TableConfig("work_type", "Типы работ", "Справочник работ сборки.", master, List.of(
                        id("work_type_id", "ID работы"),
                        text("name", "Название").required(),
                        textarea("description", "Описание")
                ), "name"),
                new TableConfig("assembly_plan", "План сборки", "Маршрут сборки вида изделия по участкам.", master, List.of(
                        id("plan_step_id", "ID этапа"),
                        fk("product_type_id", "Вид изделия", "product_type", productTypeDisplay()).required(),
                        fk("section_id", "Участок", "section", sectionDisplay()).required(),
                        fk("work_type_id", "Работа", "work_type", workTypeDisplay()).required(),
                        integer("step_order", "Порядок").required()
                ), "product_type_id, step_order"),
                new TableConfig("assembly_progress", "Ход сборки", "Фактическое выполнение этапов сборки изделия.", master, List.of(
                        id("progress_id", "ID выполнения"),
                        fk("product_id", "Изделие", "product", productDisplay()).required(),
                        fk("product_type_id", "Вид изделия", "product_type", productTypeDisplay()).required(),
                        fk("plan_step_id", "Этап плана", "assembly_plan", assemblyPlanDisplay()).required(),
                        fk("brigade_id", "Бригада", "brigade", brigadeDisplay()).required(),
                        enumColumn("status", "Статус", ASSEMBLY_STEP_STATUSES).required(),
                        date("start_date", "Дата начала"),
                        date("end_date", "Дата окончания")
                ), "product_id, plan_step_id"),

                new TableConfig("laboratory", "Лаборатории и полигоны", "Места проведения испытаний.", tester, List.of(
                        id("laboratory_id", "ID лаборатории"),
                        text("name", "Название").required(),
                        text("location", "Расположение").required(),
                        enumColumn("lab_type", "Тип", LAB_TYPES).required()
                ), "name"),
                new TableConfig("equipment", "Оборудование", "Оборудование испытательных лабораторий.", tester, List.of(
                        id("equipment_id", "ID оборудования"),
                        fk("laboratory_id", "Лаборатория", "laboratory", laboratoryDisplay()).required(),
                        text("name", "Название").required(),
                        text("equipment_type", "Тип оборудования").required(),
                        enumColumn("status", "Статус", EQUIPMENT_STATUSES).required()
                ), "laboratory_id, name"),
                new TableConfig("test_type", "Типы испытаний", "Справочник видов испытаний.", tester, List.of(
                        id("test_type_id", "ID испытания"),
                        text("name", "Название").required(),
                        textarea("description", "Описание")
                ), "name"),
                new TableConfig("test_plan", "План испытаний", "План испытаний для вида изделия.", tester, List.of(
                        id("plan_test_id", "ID этапа"),
                        fk("product_type_id", "Вид изделия", "product_type", productTypeDisplay()).required(),
                        fk("laboratory_id", "Лаборатория", "laboratory", laboratoryDisplay()).required(),
                        fk("test_type_id", "Тип испытания", "test_type", testTypeDisplay()).required(),
                        integer("step_order", "Порядок").required()
                ), "product_type_id, step_order"),
                new TableConfig("test", "Испытания", "Фактические испытания изделий.", tester, List.of(
                        id("test_id", "ID испытания"),
                        fk("product_id", "Изделие", "product", productDisplay()).required(),
                        fk("product_type_id", "Вид изделия", "product_type", productTypeDisplay()).required(),
                        fk("plan_test_id", "Этап плана", "test_plan", testPlanDisplay()).required(),
                        enumColumn("status", "Статус", TEST_STATUSES).required(),
                        timestamp("start_datetime", "Начало"),
                        timestamp("end_datetime", "Окончание")
                ), "product_id, plan_test_id"),
                new TableConfig("test_equipment", "Оборудование испытаний", "Оборудование, использованное в конкретном испытании.", tester, List.of(
                        fkPk("test_id", "Испытание", "test", testDisplay()).required(),
                        fkPk("equipment_id", "Оборудование", "equipment", equipmentDisplay()).required()
                ), "test_id, equipment_id"),
                new TableConfig("test_tester", "Участники испытаний", "Испытатели, закрепленные за испытаниями.", tester, List.of(
                        fkPk("test_id", "Испытание", "test", testDisplay()).required(),
                        fkPk("tester_id", "Испытатель", "tester", testerDisplay()).required()
                ), "test_id, tester_id")
        );
    }

    public static List<QueryDefinition> queries() {
        return List.of(
                new QueryDefinition("1", "Виды изделий по цеху и категории",
                        "Показывает виды изделий отдельной категории или все виды изделий по цеху/предприятию.",
                        new Role[]{Role.MASTER}, """
                        SELECT pt.name AS вид_изделия,
                               pc.name AS категория,
                               pgc.name AS общая_категория,
                               w.name AS цех
                        FROM product_type pt
                        JOIN product_category pc ON pc.category_id = pt.category_id
                        JOIN product_general_category pgc ON pgc.general_category_id = pc.general_category_id
                        JOIN workshop w ON w.workshop_id = pt.workshop_id
                        WHERE (:workshop_id IS NULL OR w.workshop_id = :workshop_id)
                          AND (:category_id IS NULL OR pc.category_id = :category_id)
                        ORDER BY pgc.name, pc.name, pt.name
                        """, List.of(
                        ParameterConfig.lookup("workshop_id", "Цех", "workshop", false),
                        ParameterConfig.lookup("category_id", "Категория", "product_category", false)
                )),
                new QueryDefinition("2", "Собранные изделия за период",
                        "Число и перечень собранных изделий по цеху, участку, категории или всему предприятию.",
                        new Role[]{Role.MASTER}, """
                        WITH filtered AS (
                            SELECT DISTINCT p.serial_number,
                                   pt.name AS вид_изделия,
                                   pc.name AS категория,
                                   w.name AS цех,
                                   p.assembly_end_date AS дата_завершения
                            FROM product p
                            JOIN product_type pt ON pt.product_type_id = p.product_type_id
                            JOIN product_category pc ON pc.category_id = pt.category_id
                            JOIN workshop w ON w.workshop_id = pt.workshop_id
                            WHERE p.status = 'completed'
                              AND p.assembly_end_date BETWEEN :date_from AND :date_to
                              AND (:workshop_id IS NULL OR w.workshop_id = :workshop_id)
                              AND (:category_id IS NULL OR pc.category_id = :category_id)
                              AND (:section_id IS NULL OR EXISTS (
                                  SELECT 1
                                  FROM assembly_progress ap
                                  JOIN assembly_plan apl ON apl.plan_step_id = ap.plan_step_id
                                                       AND apl.product_type_id = ap.product_type_id
                                  WHERE ap.product_id = p.product_id
                                    AND apl.section_id = :section_id
                              ))
                        )
                        SELECT COUNT(*) OVER () AS количество,
                               serial_number AS серийный_номер,
                               вид_изделия,
                               категория,
                               цех,
                               дата_завершения
                        FROM filtered
                        ORDER BY дата_завершения, серийный_номер
                        """, List.of(
                        ParameterConfig.date("date_from", "Дата с", true),
                        ParameterConfig.date("date_to", "Дата по", true),
                        ParameterConfig.lookup("workshop_id", "Цех", "workshop", false),
                        ParameterConfig.lookup("section_id", "Участок", "section", false),
                        ParameterConfig.lookup("category_id", "Категория", "product_category", false)
                )),
                new QueryDefinition("3", "Кадровый состав",
                        "Сотрудники предприятия или выбранного цеха с фильтром по типу.",
                        new Role[]{Role.EMPLOYER}, """
                        SELECT e.last_name AS фамилия,
                               e.first_name AS имя,
                               e.middle_name AS отчество,
                               e.employee_type AS тип_сотрудника,
                               w.name AS цех,
                               e.hire_date AS дата_приема,
                               e.dismissal_date AS дата_увольнения,
                               COALESCE(en.specialization, te.technology_area, tc.equipment_qualification, wr.worker_specialty::text) AS профиль
                        FROM employee e
                        JOIN workshop w ON w.workshop_id = e.workshop_id
                        LEFT JOIN engineer en ON en.employee_id = e.employee_id
                        LEFT JOIN technologist te ON te.employee_id = e.employee_id
                        LEFT JOIN technician tc ON tc.employee_id = e.employee_id
                        LEFT JOIN worker wr ON wr.employee_id = e.employee_id
                        WHERE (:employee_type::employee_type_enum IS NULL
                               OR e.employee_type = :employee_type::employee_type_enum)
                          AND (:workshop_id IS NULL OR e.workshop_id = :workshop_id)
                        ORDER BY w.name, e.employee_type, e.last_name, e.first_name
                        """, List.of(
                        ParameterConfig.lookup("workshop_id", "Цех", "workshop", false),
                        ParameterConfig.enumeration("employee_type", "Тип сотрудника", false, EMPLOYEE_TYPES)
                )),
                new QueryDefinition("4", "Участки и начальники",
                        "Перечень участков указанного цеха или всего предприятия и их начальники.",
                        new Role[]{Role.EMPLOYER}, """
                        SELECT COUNT(*) OVER () AS количество_участков,
                               s.name AS участок,
                               w.name AS цех,
                               e.last_name AS фамилия_начальника,
                               e.first_name AS имя_начальника,
                               e.middle_name AS отчество_начальника,
                               e.employee_type AS тип_начальника
                        FROM section s
                        JOIN workshop w ON w.workshop_id = s.workshop_id
                        LEFT JOIN employee e ON e.employee_id = s.head_id
                        WHERE (:workshop_id IS NULL OR w.workshop_id = :workshop_id)
                        ORDER BY w.name, s.name
                        """, List.of(
                        ParameterConfig.lookup("workshop_id", "Цех", "workshop", false)
                )),
                new QueryDefinition("5", "Работы изделия",
                        "Перечень работ, которые проходит выбранное изделие.",
                        new Role[]{Role.MASTER}, """
                        SELECT ap.step_order AS номер_этапа,
                               wt.name AS работа,
                               s.name AS участок,
                               b.name AS бригада,
                               pgr.status AS статус,
                               pgr.start_date AS начало,
                               pgr.end_date AS окончание
                        FROM product p
                        JOIN assembly_progress pgr ON pgr.product_id = p.product_id
                        JOIN assembly_plan ap ON ap.plan_step_id = pgr.plan_step_id
                                             AND ap.product_type_id = pgr.product_type_id
                        JOIN work_type wt ON wt.work_type_id = ap.work_type_id
                        JOIN section s ON s.section_id = ap.section_id
                        JOIN brigade b ON b.brigade_id = pgr.brigade_id
                        WHERE p.product_id = :product_id
                        ORDER BY ap.step_order
                        """, List.of(
                        ParameterConfig.lookup("product_id", "Изделие", "product", true)
                )),
                new QueryDefinition("6", "Состав бригад",
                        "Состав бригад выбранного участка или цеха.",
                        new Role[]{Role.EMPLOYER, Role.MASTER}, """
                        SELECT b.name AS бригада,
                               s.name AS участок,
                               ws.name AS цех,
                               COUNT(*) OVER (PARTITION BY b.brigade_id) AS работников_в_бригаде,
                               e.last_name AS фамилия,
                               e.first_name AS имя,
                               e.middle_name AS отчество,
                               w.worker_specialty AS специальность,
                               w.grade AS разряд
                        FROM worker w
                        JOIN employee e ON e.employee_id = w.employee_id
                        JOIN brigade b ON b.brigade_id = w.brigade_id
                        JOIN section s ON s.section_id = b.section_id
                        JOIN workshop ws ON ws.workshop_id = s.workshop_id
                        WHERE (:section_id IS NULL OR s.section_id = :section_id)
                          AND (:workshop_id IS NULL OR ws.workshop_id = :workshop_id)
                        ORDER BY ws.name, s.name, b.name, e.last_name
                        """, List.of(
                        ParameterConfig.lookup("workshop_id", "Цех", "workshop", false),
                        ParameterConfig.lookup("section_id", "Участок", "section", false)
                )),
                new QueryDefinition("7", "Мастера участка или цеха",
                        "Список мастеров выбранного участка или цеха.",
                        new Role[]{Role.EMPLOYER}, """
                        SELECT w.name AS цех,
                               s.name AS участок,
                               e.last_name AS фамилия,
                               e.first_name AS имя,
                               e.middle_name AS отчество,
                               e.hire_date AS дата_приема
                        FROM master m
                        JOIN employee e ON e.employee_id = m.employee_id
                        JOIN section s ON s.section_id = m.section_id
                        JOIN workshop w ON w.workshop_id = s.workshop_id
                        WHERE (:section_id IS NULL OR s.section_id = :section_id)
                          AND (:workshop_id IS NULL OR w.workshop_id = :workshop_id)
                        ORDER BY w.name, s.name, e.last_name, e.first_name
                        """, List.of(
                        ParameterConfig.lookup("workshop_id", "Цех", "workshop", false),
                        ParameterConfig.lookup("section_id", "Участок", "section", false)
                )),
                new QueryDefinition("8", "Изделия в текущей сборке",
                        "Изделия, которые сейчас собираются на выбранном участке, в цехе или по предприятию.",
                        new Role[]{Role.MASTER}, """
                        SELECT ws.name AS цех,
                               s.name AS участок,
                               pc.name AS категория,
                               pt.name AS вид_изделия,
                               p.serial_number AS серийный_номер,
                               apl.step_order AS номер_этапа,
                               wt.name AS текущая_работа,
                               apr.start_date AS начало_этапа
                        FROM product p
                        JOIN product_type pt ON pt.product_type_id = p.product_type_id
                        JOIN product_category pc ON pc.category_id = pt.category_id
                        JOIN assembly_progress apr ON apr.product_id = p.product_id
                        JOIN assembly_plan apl ON apl.plan_step_id = apr.plan_step_id
                                             AND apl.product_type_id = apr.product_type_id
                        JOIN work_type wt ON wt.work_type_id = apl.work_type_id
                        JOIN section s ON s.section_id = apl.section_id
                        JOIN workshop ws ON ws.workshop_id = s.workshop_id
                        WHERE p.status = 'in_assembly'
                          AND apr.status = 'in_progress'
                          AND (:workshop_id IS NULL OR ws.workshop_id = :workshop_id)
                          AND (:section_id IS NULL OR s.section_id = :section_id)
                          AND (:category_id IS NULL OR pc.category_id = :category_id)
                        ORDER BY ws.name, s.name, pc.name, pt.name, p.serial_number
                        """, List.of(
                        ParameterConfig.lookup("workshop_id", "Цех", "workshop", false),
                        ParameterConfig.lookup("section_id", "Участок", "section", false),
                        ParameterConfig.lookup("category_id", "Категория", "product_category", false)
                )),
                new QueryDefinition("9", "Бригады изделия",
                        "Бригады и рабочие, участвующие в сборке выбранного изделия.",
                        new Role[]{Role.MASTER}, """
                        SELECT b.name AS бригада,
                               apl.step_order AS номер_этапа,
                               wt.name AS работа,
                               apr.status AS статус_этапа,
                               e.last_name AS фамилия,
                               e.first_name AS имя,
                               e.middle_name AS отчество,
                               w.worker_specialty AS специальность,
                               w.grade AS разряд
                        FROM product p
                        JOIN assembly_progress apr ON apr.product_id = p.product_id
                        JOIN assembly_plan apl ON apl.plan_step_id = apr.plan_step_id
                                             AND apl.product_type_id = apr.product_type_id
                        JOIN work_type wt ON wt.work_type_id = apl.work_type_id
                        JOIN brigade b ON b.brigade_id = apr.brigade_id
                        JOIN worker w ON w.brigade_id = b.brigade_id
                        JOIN employee e ON e.employee_id = w.employee_id
                        WHERE p.product_id = :product_id
                        ORDER BY b.name, apl.step_order, e.last_name
                        """, List.of(
                        ParameterConfig.lookup("product_id", "Изделие", "product", true)
                )),
                new QueryDefinition("10", "Лаборатории изделия",
                        "Лаборатории, участвующие в испытаниях выбранного изделия.",
                        new Role[]{Role.TESTER}, """
                        SELECT l.name AS лаборатория,
                               l.location AS расположение,
                               l.lab_type AS тип,
                               tt.name AS испытание,
                               tp.step_order AS этап,
                               t.status AS статус_испытания,
                               t.start_datetime AS начало,
                               t.end_datetime AS окончание
                        FROM test t
                        JOIN product p ON p.product_id = t.product_id
                        JOIN test_plan tp ON tp.plan_test_id = t.plan_test_id
                                         AND tp.product_type_id = t.product_type_id
                        JOIN laboratory l ON l.laboratory_id = tp.laboratory_id
                        JOIN test_type tt ON tt.test_type_id = tp.test_type_id
                        WHERE p.product_id = :product_id
                          AND t.status IN ('in_progress', 'passed', 'failed')
                        ORDER BY l.name, tp.step_order
                        """, List.of(
                        ParameterConfig.lookup("product_id", "Изделие", "product", true)
                )),
                new QueryDefinition("11", "Изделия на испытаниях в лаборатории",
                        "Изделия выбранной категории или все изделия, проходившие испытания в лаборатории за период.",
                        new Role[]{Role.TESTER}, """
                        SELECT DISTINCT pc.name AS категория,
                               pt.name AS вид_изделия,
                               p.serial_number AS серийный_номер,
                               t.status AS статус_испытания,
                               t.start_datetime AS начало,
                               t.end_datetime AS окончание,
                               l.name AS лаборатория
                        FROM test t
                        JOIN test_plan tp ON tp.plan_test_id = t.plan_test_id
                                         AND tp.product_type_id = t.product_type_id
                        JOIN laboratory l ON l.laboratory_id = tp.laboratory_id
                        JOIN product p ON p.product_id = t.product_id
                        JOIN product_type pt ON pt.product_type_id = p.product_type_id
                        JOIN product_category pc ON pc.category_id = pt.category_id
                        WHERE l.laboratory_id = :laboratory_id
                          AND t.status IN ('in_progress', 'passed', 'failed')
                          AND t.start_datetime <= :period_end
                          AND (t.end_datetime IS NULL OR t.end_datetime >= :period_start)
                          AND (:category_id IS NULL OR pc.category_id = :category_id)
                        ORDER BY категория, вид_изделия, серийный_номер
                        """, List.of(
                        ParameterConfig.lookup("laboratory_id", "Лаборатория", "laboratory", true),
                        ParameterConfig.dateStartTs("period_start", "Период с", true),
                        ParameterConfig.dateEndTs("period_end", "Период по", true),
                        ParameterConfig.lookup("category_id", "Категория", "product_category", false)
                )),
                new QueryDefinition("12", "Испытатели за период",
                        "Испытатели, участвовавшие в испытаниях изделия, категории или всех изделий в лаборатории.",
                        new Role[]{Role.TESTER}, """
                        SELECT pc.name AS категория_изделия,
                               e.last_name AS фамилия,
                               e.first_name AS имя,
                               e.middle_name AS отчество,
                               tr.qualification AS квалификация,
                               tr.clearance_level AS уровень_допуска,
                               COUNT(DISTINCT t.test_id) AS количество_испытаний
                        FROM test t
                        JOIN test_tester ttst ON ttst.test_id = t.test_id
                        JOIN tester tr ON tr.tester_id = ttst.tester_id
                        JOIN employee e ON e.employee_id = tr.employee_id
                        JOIN test_plan tp ON tp.plan_test_id = t.plan_test_id
                                         AND tp.product_type_id = t.product_type_id
                        JOIN laboratory l ON l.laboratory_id = tp.laboratory_id
                        JOIN product p ON p.product_id = t.product_id
                        JOIN product_type pt ON pt.product_type_id = p.product_type_id
                        JOIN product_category pc ON pc.category_id = pt.category_id
                        WHERE l.laboratory_id = :laboratory_id
                          AND t.status IN ('in_progress', 'passed', 'failed')
                          AND t.start_datetime <= :period_end
                          AND (t.end_datetime IS NULL OR t.end_datetime >= :period_start)
                          AND (:category_id IS NULL OR pc.category_id = :category_id)
                          AND (CAST(:product_serial AS text) IS NULL
                               OR p.serial_number ILIKE '%' || CAST(:product_serial AS text) || '%')
                        GROUP BY pc.name, e.employee_id, e.last_name, e.first_name, e.middle_name, tr.qualification, tr.clearance_level
                        ORDER BY pc.name, e.last_name
                        """, List.of(
                        ParameterConfig.lookup("laboratory_id", "Лаборатория", "laboratory", true),
                        ParameterConfig.dateStartTs("period_start", "Период с", true),
                        ParameterConfig.dateEndTs("period_end", "Период по", true),
                        ParameterConfig.lookup("category_id", "Категория", "product_category", false),
                        ParameterConfig.text("product_serial", "Серийный номер", false)
                )),
                new QueryDefinition("13", "Оборудование испытаний",
                        "Оборудование, использованное при испытаниях изделия, категории или всех изделий.",
                        new Role[]{Role.TESTER}, """
                        SELECT e.name AS оборудование,
                               e.equipment_type AS тип_оборудования,
                               e.status AS статус,
                               COUNT(DISTINCT t.test_id) AS количество_использований,
                               COUNT(DISTINCT p.product_id) AS количество_изделий
                        FROM test t
                        JOIN test_equipment te ON te.test_id = t.test_id
                        JOIN equipment e ON e.equipment_id = te.equipment_id
                        JOIN test_plan tp ON tp.plan_test_id = t.plan_test_id
                                         AND tp.product_type_id = t.product_type_id
                        JOIN laboratory l ON l.laboratory_id = tp.laboratory_id
                        JOIN product p ON p.product_id = t.product_id
                        JOIN product_type pt ON pt.product_type_id = p.product_type_id
                        JOIN product_category pc ON pc.category_id = pt.category_id
                        WHERE l.laboratory_id = :laboratory_id
                          AND t.status IN ('in_progress', 'passed', 'failed')
                          AND t.start_datetime <= :period_end
                          AND (t.end_datetime IS NULL OR t.end_datetime >= :period_start)
                          AND (:category_id IS NULL OR pc.category_id = :category_id)
                          AND (CAST(:product_serial AS text) IS NULL
                               OR p.serial_number ILIKE '%' || CAST(:product_serial AS text) || '%')
                        GROUP BY e.equipment_id, e.name, e.equipment_type, e.status
                        ORDER BY e.name, количество_использований DESC
                        """, List.of(
                        ParameterConfig.lookup("laboratory_id", "Лаборатория", "laboratory", true),
                        ParameterConfig.dateStartTs("period_start", "Период с", true),
                        ParameterConfig.dateEndTs("period_end", "Период по", true),
                        ParameterConfig.lookup("category_id", "Категория", "product_category", false),
                        ParameterConfig.text("product_serial", "Серийный номер", false)
                )),
                new QueryDefinition("14", "Количество текущих изделий",
                        "Число и перечень изделий, собираемых сейчас по цеху, участку, категории или предприятию.",
                        new Role[]{Role.MASTER}, """
                        WITH current_products AS (
                            SELECT DISTINCT ws.name AS цех,
                                   pc.name AS категория,
                                   pt.name AS вид_изделия,
                                   p.serial_number AS серийный_номер,
                                   p.assembly_start_date AS дата_начала_сборки
                            FROM product p
                            JOIN product_type pt ON pt.product_type_id = p.product_type_id
                            JOIN product_category pc ON pc.category_id = pt.category_id
                            JOIN assembly_progress apr ON apr.product_id = p.product_id
                            JOIN assembly_plan apl ON apl.plan_step_id = apr.plan_step_id
                                                 AND apl.product_type_id = apr.product_type_id
                            JOIN section s ON s.section_id = apl.section_id
                            JOIN workshop ws ON ws.workshop_id = s.workshop_id
                            WHERE p.status = 'in_assembly'
                              AND apr.status = 'in_progress'
                              AND (:workshop_id IS NULL OR ws.workshop_id = :workshop_id)
                              AND (:section_id IS NULL OR s.section_id = :section_id)
                              AND (:category_id IS NULL OR pc.category_id = :category_id)
                        )
                        SELECT COUNT(*) OVER () AS всего_изделий,
                               цех,
                               категория,
                               вид_изделия,
                               серийный_номер,
                               дата_начала_сборки
                        FROM current_products
                        ORDER BY категория, вид_изделия, серийный_номер
                        """, List.of(
                        ParameterConfig.lookup("workshop_id", "Цех", "workshop", false),
                        ParameterConfig.lookup("section_id", "Участок", "section", false),
                        ParameterConfig.lookup("category_id", "Категория", "product_category", false)
                ))
        );
    }

    private static ColumnConfig id(String name, String label) {
        return ColumnConfig.of(name, label, ColumnKind.INTEGER).primaryKey().autoGenerated().hidden();
    }

    private static ColumnConfig text(String name, String label) {
        return ColumnConfig.of(name, label, ColumnKind.TEXT);
    }

    private static ColumnConfig textarea(String name, String label) {
        return ColumnConfig.of(name, label, ColumnKind.TEXTAREA);
    }

    private static ColumnConfig integer(String name, String label) {
        return ColumnConfig.of(name, label, ColumnKind.INTEGER);
    }

    private static ColumnConfig date(String name, String label) {
        return ColumnConfig.of(name, label, ColumnKind.DATE);
    }

    private static ColumnConfig timestamp(String name, String label) {
        return ColumnConfig.of(name, label, ColumnKind.TIMESTAMP);
    }

    private static ColumnConfig bool(String name, String label) {
        return ColumnConfig.of(name, label, ColumnKind.BOOLEAN);
    }

    private static ColumnConfig enumColumn(String name, String label, String... values) {
        return ColumnConfig.of(name, label, ColumnKind.ENUM).enumValues(values);
    }

    private static ColumnConfig fk(String name, String label, String lookup, String displaySql) {
        return ColumnConfig.of(name, label, ColumnKind.LOOKUP).lookup(lookup, displaySql);
    }

    private static ColumnConfig fkPk(String name, String label, String lookup, String displaySql) {
        return fk(name, label, lookup, displaySql).primaryKey();
    }

    public static String workshopDisplay() {
        return "(SELECT w.name FROM workshop w WHERE w.workshop_id = %s)";
    }

    public static String sectionDisplay() {
        return "(SELECT w.name || ' / ' || s.name FROM section s JOIN workshop w ON w.workshop_id = s.workshop_id WHERE s.section_id = %s)";
    }

    public static String employeeDisplay() {
        return "(SELECT e.last_name || ' ' || e.first_name || COALESCE(' ' || e.middle_name, '') || ' / ' || CASE e.employee_type::text WHEN 'engineer' THEN 'инженер' WHEN 'technologist' THEN 'технолог' WHEN 'technician' THEN 'техник' WHEN 'worker' THEN 'рабочий' ELSE e.employee_type::text END FROM employee e WHERE e.employee_id = %s)";
    }

    public static String workerDisplay() {
        return "(SELECT e.last_name || ' ' || e.first_name || COALESCE(' ' || e.middle_name, '') || ' / ' || CASE w.worker_specialty::text WHEN 'assembler' THEN 'сборщик' WHEN 'turner' THEN 'токарь' WHEN 'locksmith' THEN 'слесарь' WHEN 'welder' THEN 'сварщик' WHEN 'other' THEN 'другая' ELSE w.worker_specialty::text END FROM worker w JOIN employee e ON e.employee_id = w.employee_id WHERE w.employee_id = %s)";
    }

    public static String brigadeDisplay() {
        return "(SELECT s.name || ' / ' || b.name FROM brigade b JOIN section s ON s.section_id = b.section_id WHERE b.brigade_id = %s)";
    }

    public static String generalCategoryDisplay() {
        return "(SELECT pgc.name FROM product_general_category pgc WHERE pgc.general_category_id = %s)";
    }

    public static String categoryDisplay() {
        return "(SELECT pgc.name || ' / ' || pc.name FROM product_category pc JOIN product_general_category pgc ON pgc.general_category_id = pc.general_category_id WHERE pc.category_id = %s)";
    }

    public static String attributeDisplay() {
        return "(SELECT pc.name || ' / ' || ca.attribute_name FROM category_attribute ca JOIN product_category pc ON pc.category_id = ca.category_id WHERE ca.attribute_id = %s)";
    }

    public static String attributeNameDisplay() {
        return "(SELECT ca.attribute_name FROM category_attribute ca WHERE ca.attribute_id = %s)";
    }

    public static String productTypeDisplay() {
        return "(SELECT pt.name || ' / ' || pc.name FROM product_type pt JOIN product_category pc ON pc.category_id = pt.category_id WHERE pt.product_type_id = %s)";
    }

    public static String productDisplay() {
        return "(SELECT p.serial_number || ' / ' || pt.name || ' / ' || CASE p.status::text WHEN 'in_assembly' THEN 'на сборке' WHEN 'in_testing' THEN 'на испытаниях' WHEN 'completed' THEN 'завершено' ELSE p.status::text END FROM product p JOIN product_type pt ON pt.product_type_id = p.product_type_id WHERE p.product_id = %s)";
    }

    public static String workTypeDisplay() {
        return "(SELECT wt.name FROM work_type wt WHERE wt.work_type_id = %s)";
    }

    public static String assemblyPlanDisplay() {
        return "(SELECT pt.name || ' / этап ' || ap.step_order || ' / ' || wt.name FROM assembly_plan ap JOIN product_type pt ON pt.product_type_id = ap.product_type_id JOIN work_type wt ON wt.work_type_id = ap.work_type_id WHERE ap.plan_step_id = %s)";
    }

    public static String laboratoryDisplay() {
        return "(SELECT l.name || ' / ' || CASE l.lab_type::text WHEN 'laboratory' THEN 'лаборатория' WHEN 'polygon' THEN 'полигон' ELSE l.lab_type::text END FROM laboratory l WHERE l.laboratory_id = %s)";
    }

    public static String equipmentDisplay() {
        return "(SELECT l.name || ' / ' || e.name || ' / ' || CASE e.status::text WHEN 'operational' THEN 'в работе' WHEN 'maintenance' THEN 'обслуживание' WHEN 'decommissioned' THEN 'списано' ELSE e.status::text END FROM equipment e JOIN laboratory l ON l.laboratory_id = e.laboratory_id WHERE e.equipment_id = %s)";
    }

    public static String testTypeDisplay() {
        return "(SELECT tt.name FROM test_type tt WHERE tt.test_type_id = %s)";
    }

    public static String testPlanDisplay() {
        return "(SELECT pt.name || ' / этап ' || tp.step_order || ' / ' || tt.name FROM test_plan tp JOIN product_type pt ON pt.product_type_id = tp.product_type_id JOIN test_type tt ON tt.test_type_id = tp.test_type_id WHERE tp.plan_test_id = %s)";
    }

    public static String testDisplay() {
        return "(SELECT p.serial_number || ' / ' || tt.name || ' / ' || CASE t.status::text WHEN 'pending' THEN 'ожидает' WHEN 'in_progress' THEN 'в работе' WHEN 'passed' THEN 'пройдено' WHEN 'failed' THEN 'не пройдено' ELSE t.status::text END FROM test t JOIN product p ON p.product_id = t.product_id JOIN test_plan tp ON tp.plan_test_id = t.plan_test_id JOIN test_type tt ON tt.test_type_id = tp.test_type_id WHERE t.test_id = %s)";
    }

    public static String testerDisplay() {
        return "(SELECT e.last_name || ' ' || e.first_name || COALESCE(' ' || e.middle_name, '') || ' / ' || tr.qualification FROM tester tr JOIN employee e ON e.employee_id = tr.employee_id WHERE tr.tester_id = %s)";
    }
}
