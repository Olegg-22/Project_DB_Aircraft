-- ============================================================
-- ЗАПОЛНЕНИЕ БАЗЫ ДАННЫХ ТЕСТОВЫМИ ДАННЫМИ
-- ============================================================

-- ============================================================
-- 1. ОРГАНИЗАЦИОННАЯ СТРУКТУРА
-- ============================================================

-- Цеха (без начальников пока — добавим позже)
INSERT INTO workshop (workshop_id, name) VALUES
                                             (1, 'Цех сборки самолётов'),
                                             (2, 'Цех сборки ракет');

-- Участки (без начальников пока)
INSERT INTO section (section_id, workshop_id, name) VALUES
                                                        (1, 1, 'Участок фюзеляжа'),
                                                        (2, 1, 'Участок двигателей'),
                                                        (3, 2, 'Участок корпуса ракеты');

-- ============================================================
-- 2. КАДРЫ
-- ============================================================

-- Сотрудники
INSERT INTO employee (employee_id, last_name, first_name, middle_name, birth_date, hire_date, employee_type, workshop_id) VALUES
-- ИТР
(1, 'Иванов', 'Пётр', 'Сергеевич', '1975-03-15', '2010-06-01', 'engineer', 1),
(2, 'Петрова', 'Анна', 'Викторовна', '1980-07-22', '2015-09-01', 'technologist', 1),
(3, 'Сидоров', 'Иван', 'Петрович', '1985-11-10', '2018-03-15', 'technician', 2),
-- Рабочие
(4, 'Козлов', 'Алексей', 'Иванович', '1990-05-20', '2019-01-10', 'worker', 1),
(5, 'Смирнов', 'Дмитрий', 'Алексеевич', '1988-09-05', '2017-04-01', 'worker', 1),
(6, 'Волков', 'Сергей', 'Николаевич', '1992-12-03', '2020-02-15', 'worker', 2);

-- Инженеры (подтип ИТР)
INSERT INTO engineer (employee_id, specialization, academic_degree) VALUES
    (1, 'Аэродинамика', 'к.т.н.');

-- Технологи (подтип ИТР)
INSERT INTO technologist (employee_id, technology_area, certification_level) VALUES
    (2, 'Сварка титановых сплавов', 'Высший');

-- Техники (подтип ИТР)
INSERT INTO technician (employee_id, equipment_qualification, safety_clearance_level) VALUES
    (3, 'Испытательное оборудование', 4);

-- Бригады (без бригадиров пока)
INSERT INTO brigade (brigade_id, name, section_id) VALUES
                                                       (1, 'Бригада №1', 1),
                                                       (2, 'Бригада №2', 2);

-- Рабочие (подтип)
INSERT INTO worker (employee_id, worker_specialty, grade, brigade_id) VALUES
                                                                          (4, 'assembler', 5, 1),
                                                                          (5, 'welder', 6, 1),
                                                                          (6, 'assembler', 4, 2);

-- Назначаем бригадиров
UPDATE brigade SET foreman_id = 5 WHERE brigade_id = 1;
UPDATE brigade SET foreman_id = 6 WHERE brigade_id = 2;

-- Назначаем начальников цехов
UPDATE workshop SET head_id = 1 WHERE workshop_id = 1;
UPDATE workshop SET head_id = 3 WHERE workshop_id = 2;

-- Назначаем начальников участков
UPDATE section SET head_id = 1 WHERE section_id = 1;
UPDATE section SET head_id = 2 WHERE section_id = 2;
UPDATE section SET head_id = 3 WHERE section_id = 3;

-- Мастера
INSERT INTO master (master_id, employee_id, section_id) VALUES
    (1, 2, 1);

-- Испытатели
INSERT INTO tester (tester_id, employee_id, qualification, clearance_level) VALUES
    (1, 3, 'Испытания авиационной техники', 5);

-- ============================================================
-- 3. ИЗДЕЛИЯ
-- ============================================================

-- Общие категории
INSERT INTO product_general_category (general_category_id, name) VALUES
                                                                     (1, 'Самолёты'),
                                                                     (2, 'Ракеты');

-- Конкретные категории
INSERT INTO product_category (category_id, general_category_id, name) VALUES
                                                                          (1, 1, 'Военные самолёты'),
                                                                          (2, 1, 'Гражданские самолёты'),
                                                                          (3, 2, 'Авиационные ракеты');

-- Специфические атрибуты категорий
INSERT INTO category_attribute (attribute_id, category_id, attribute_name, attribute_type, is_required) VALUES
                                                                                                            (1, 1, 'Число двигателей', 'integer', TRUE),
                                                                                                            (2, 1, 'Максимальная скорость', 'integer', TRUE),
                                                                                                            (3, 3, 'Мощность заряда', 'decimal', TRUE);

-- Виды/модели изделий
INSERT INTO product_type (product_type_id, category_id, name, workshop_id) VALUES
                                                                               (1, 1, 'Су-35', 1),
                                                                               (2, 3, 'Р-73', 2);

-- Значения атрибутов для моделей
INSERT INTO product_type_attribute_value (product_type_id, attribute_id, value_text) VALUES
                                                                                         (1, 1, '2'),
                                                                                         (1, 2, '2500'),
                                                                                         (2, 3, '7.4');

-- Экземпляры изделий
INSERT INTO product (product_id, product_type_id, serial_number, status, assembly_start_date) VALUES
                                                                                                  (1, 1, 'SU35-0847', 'in_assembly', '2024-01-15'),
                                                                                                  (2, 2, 'R73-0012', 'in_assembly', '2024-02-01');

-- ============================================================
-- 4. ПЛАН СБОРКИ
-- ============================================================

-- Типы работ
INSERT INTO work_type (work_type_id, name, description) VALUES
                                                            (1, 'Сварка корпуса', 'Сварка основных элементов корпуса'),
                                                            (2, 'Монтаж двигателя', 'Установка и подключение двигателей');

-- План сборки для Су-35
INSERT INTO assembly_plan (plan_step_id, product_type_id, section_id, work_type_id, step_order) VALUES
                                                                                                    (1, 1, 1, 1, 1),
                                                                                                    (2, 1, 2, 2, 2);

-- План сборки для Р-73
INSERT INTO assembly_plan (plan_step_id, product_type_id, section_id, work_type_id, step_order) VALUES
    (3, 2, 3, 1, 1);

-- Прогресс сборки Су-35 (борт SU35-0847)
INSERT INTO assembly_progress (progress_id, product_id, plan_step_id, brigade_id, status, start_date, end_date) VALUES
                                                                                                                    (1, 1, 1, 1, 'completed', '2024-01-15', '2024-02-10'),
                                                                                                                    (2, 1, 2, 2, 'in_progress', '2024-02-11', NULL);

-- Прогресс сборки Р-73
INSERT INTO assembly_progress (progress_id, product_id, plan_step_id, brigade_id, status, start_date) VALUES
    (3, 2, 3, 2, 'in_progress', '2024-02-01');

-- ============================================================
-- 5. ИСПЫТАНИЯ
-- ============================================================

-- Лаборатории
INSERT INTO laboratory (laboratory_id, name, location, lab_type) VALUES
                                                                     (1, 'Лётно-испытательная станция', 'Ангар №5', 'polygon'),
                                                                     (2, 'Лаборатория статических испытаний', 'Корпус Б', 'laboratory');

-- Оборудование
INSERT INTO equipment (equipment_id, laboratory_id, name, equipment_type, status) VALUES
                                                                                      (1, 1, 'Стенд лётных испытаний', 'Испытательный стенд', 'operational'),
                                                                                      (2, 2, 'Пресс нагрузочный', 'Силовое оборудование', 'operational');

-- Типы испытаний
INSERT INTO test_type (test_type_id, name, description) VALUES
                                                            (1, 'Лётные испытания', 'Проверка лётных характеристик'),
                                                            (2, 'Статические испытания', 'Проверка прочности конструкции');

-- План испытаний для Су-35
INSERT INTO test_plan (plan_test_id, product_type_id, laboratory_id, test_type_id, step_order) VALUES
                                                                                                   (1, 1, 2, 2, 1),
                                                                                                   (2, 1, 1, 1, 2);

-- План испытаний для Р-73
INSERT INTO test_plan (plan_test_id, product_type_id, laboratory_id, test_type_id, step_order) VALUES
    (3, 2, 2, 2, 1);

-- ============================================================
-- 6. УЧЁТ КАДРОВ
-- ============================================================

-- События по кадрам
INSERT INTO employee_event (event_id, employee_id, event_type, event_date, to_workshop_id, notes) VALUES
                                                                                                      (1, 1, 'hire', '2010-06-01', 1, 'Приём на работу'),
                                                                                                      (2, 4, 'hire', '2019-01-10', 1, 'Приём на работу'),
                                                                                                      (3, 5, 'promotion', '2023-01-15', NULL, 'Назначен бригадиром бригады №1');

-- ============================================================
-- СБРОС SEQUENCES (чтобы следующие INSERT работали корректно)
-- ============================================================

SELECT setval('workshop_workshop_id_seq', (SELECT MAX(workshop_id) FROM workshop));
SELECT setval('section_section_id_seq', (SELECT MAX(section_id) FROM section));
SELECT setval('employee_employee_id_seq', (SELECT MAX(employee_id) FROM employee));
SELECT setval('brigade_brigade_id_seq', (SELECT MAX(brigade_id) FROM brigade));
SELECT setval('master_master_id_seq', (SELECT MAX(master_id) FROM master));
SELECT setval('tester_tester_id_seq', (SELECT MAX(tester_id) FROM tester));
SELECT setval('product_general_category_general_category_id_seq', (SELECT MAX(general_category_id) FROM product_general_category));
SELECT setval('product_category_category_id_seq', (SELECT MAX(category_id) FROM product_category));
SELECT setval('category_attribute_attribute_id_seq', (SELECT MAX(attribute_id) FROM category_attribute));
SELECT setval('product_type_product_type_id_seq', (SELECT MAX(product_type_id) FROM product_type));
SELECT setval('product_product_id_seq', (SELECT MAX(product_id) FROM product));
SELECT setval('work_type_work_type_id_seq', (SELECT MAX(work_type_id) FROM work_type));
SELECT setval('assembly_plan_plan_step_id_seq', (SELECT MAX(plan_step_id) FROM assembly_plan));
SELECT setval('assembly_progress_progress_id_seq', (SELECT MAX(progress_id) FROM assembly_progress));
SELECT setval('laboratory_laboratory_id_seq', (SELECT MAX(laboratory_id) FROM laboratory));
SELECT setval('equipment_equipment_id_seq', (SELECT MAX(equipment_id) FROM equipment));
SELECT setval('test_type_test_type_id_seq', (SELECT MAX(test_type_id) FROM test_type));
SELECT setval('test_plan_plan_test_id_seq', (SELECT MAX(plan_test_id) FROM test_plan));
SELECT setval('employee_event_event_id_seq', (SELECT MAX(event_id) FROM employee_event));