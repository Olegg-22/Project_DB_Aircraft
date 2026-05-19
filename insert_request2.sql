-- ============================================================
-- ДОПОЛНЕНИЕ ДАННЫХ до 5–10 строк в основных таблицах
-- ============================================================

-- 1. ЦЕХА (добавляем ещё 3 цеха, всего будет 5)
INSERT INTO workshop (workshop_id, name) VALUES
                                             (3, 'Цех вертолётов'),
                                             (4, 'Цех БПЛА'),
                                             (5, 'Испытательный центр');

-- 2. УЧАСТКИ (добавляем ещё 6 участков, всего будет 9)
INSERT INTO section (section_id, workshop_id, name) VALUES
                                                        (4, 1, 'Участок крыла самолёта'),
                                                        (5, 3, 'Участок фюзеляжа вертолёта'),
                                                        (6, 3, 'Участок винтов вертолёта'),
                                                        (7, 4, 'Участок сборки БПЛА'),
                                                        (8, 5, 'Лаборатория статических испытаний'),
                                                        (9, 5, 'Климатическая камера');

-- 3. СОТРУДНИКИ (добавляем новых сотрудников, ID 7–13)
INSERT INTO employee (employee_id, last_name, first_name, middle_name, birth_date, hire_date, employee_type, workshop_id) VALUES
                                                                                                                              -- Новые ИТР
                                                                                                                              (7, 'Григорьев', 'Олег', 'Борисович', '1982-04-12', '2012-07-15', 'engineer', 3),
                                                                                                                              (8, 'Соколова', 'Марина', 'Игоревна', '1990-06-25', '2020-11-10', 'technologist', 3),
                                                                                                                              (9, 'Морозов', 'Илья', 'Сергеевич', '1988-11-30', '2019-03-01', 'technician', 5),
                                                                                                                              -- Новые рабочие
                                                                                                                              (10, 'Зайцев', 'Роман', 'Олегович', '1993-12-05', '2021-05-15', 'worker', 3),
                                                                                                                              (11, 'Фёдоров', 'Денис', 'Александрович', '1991-07-11', '2023-03-10', 'worker', 4),
                                                                                                                              (12, 'Жуков', 'Максим', 'Павлович', '1995-01-20', '2022-08-01', 'worker', 5),
                                                                                                                              (13, 'Попов', 'Артем', 'Дмитриевич', '1994-05-10', '2023-06-20', 'worker', 2);

-- 4. ПОДТИПЫ ИТР (привязываем новых сотрудников)
INSERT INTO engineer (employee_id, specialization, academic_degree) VALUES
    (7, 'Гидродинамика', 'д.ф.-м.н.');

INSERT INTO technologist (employee_id, technology_area, certification_level) VALUES
    (8, 'Клеевые соединения композитов', 'Средний');

INSERT INTO technician (employee_id, equipment_qualification, safety_clearance_level) VALUES
    (9, 'Диагностическое оборудование', 5);

-- 5. БРИГАДЫ (добавляем новые бригады, ID 3–5)
INSERT INTO brigade (brigade_id, name, section_id) VALUES
                                                       (3, 'Бригада №3', 4),
                                                       (4, 'Бригада №4', 5),
                                                       (5, 'Бригада №5', 7);

-- 6. РАБОЧИЕ (подключаем новых рабочих к бригадам)
INSERT INTO worker (employee_id, worker_specialty, grade, brigade_id) VALUES
                                                                          (10, 'assembler', 5, 3),
                                                                          (11, 'welder', 4, 4),
                                                                          (12, 'turner', 6, 5),
                                                                          (13, 'locksmith', 5, 1);

-- 7. НАЗНАЧЕНИЕ БРИГАДИРОВ ДЛЯ НОВЫХ БРИГАД
UPDATE brigade SET foreman_id = 10 WHERE brigade_id = 3;
UPDATE brigade SET foreman_id = 12 WHERE brigade_id = 4;
UPDATE brigade SET foreman_id = 11 WHERE brigade_id = 5;

-- 8. НАЗНАЧЕНИЕ НАЧАЛЬНИКОВ НОВЫХ ЦЕХОВ
UPDATE workshop SET head_id = 7 WHERE workshop_id = 3;
UPDATE workshop SET head_id = 9 WHERE workshop_id = 4;
UPDATE workshop SET head_id = 12 WHERE workshop_id = 5;

-- 9. НАЗНАЧЕНИЕ НАЧАЛЬНИКОВ НОВЫХ УЧАСТКОВ
UPDATE section SET head_id = 7 WHERE section_id = 5;
UPDATE section SET head_id = 8 WHERE section_id = 6;
UPDATE section SET head_id = 9 WHERE section_id = 8;
UPDATE section SET head_id = 12 WHERE section_id = 9;

-- 10. МАСТЕРА (добавляем новых мастеров)
INSERT INTO master (master_id, employee_id, section_id) VALUES
                                                            (2, 8, 5),
                                                            (3, 9, 8);

-- 11. ИСПЫТАТЕЛИ (добавляем новых испытателей)
INSERT INTO tester (tester_id, employee_id, qualification, clearance_level) VALUES
                                                                                (2, 9, 'Испытания БПЛА', 4),
                                                                                (3, 7, 'Испытания вертолётной техники', 5);

-- 12. КАТЕГОРИИ ИЗДЕЛИЙ (добавляем общие категории)
INSERT INTO product_general_category (general_category_id, name) VALUES
                                                                     (3, 'Вертолёты'),
                                                                     (4, 'Беспилотные летательные аппараты');

-- 13. КОНКРЕТНЫЕ КАТЕГОРИИ ИЗДЕЛИЙ
INSERT INTO product_category (category_id, general_category_id, name) VALUES
                                                                          (4, 3, 'Военные вертолёты'),
                                                                          (5, 3, 'Гражданские вертолёты'),
                                                                          (6, 4, 'Разведывательные БПЛА');

-- 14. АТРИБУТЫ КАТЕГОРИЙ
INSERT INTO category_attribute (attribute_id, category_id, attribute_name, attribute_type, is_required) VALUES
                                                                                                            (4, 4, 'Грузоподъёмность', 'integer', TRUE),
                                                                                                            (5, 4, 'Максимальная дальность', 'integer', TRUE),
                                                                                                            (6, 5, 'Пассажировместимость', 'integer', TRUE),
                                                                                                            (7, 6, 'Радиус действия', 'decimal', TRUE);

-- 15. МОДЕЛИ ИЗДЕЛИЙ
INSERT INTO product_type (product_type_id, category_id, name, workshop_id) VALUES
                                                                               (3, 4, 'Ми-28', 3),
                                                                               (4, 5, 'Ми-38', 3),
                                                                               (5, 6, 'Орлан-10', 4);

-- 16. ЗНАЧЕНИЯ АТРИБУТОВ МОДЕЛЕЙ
INSERT INTO product_type_attribute_value (product_type_id, attribute_id, value_text) VALUES
                                                                                         (3, 4, '2400'),
                                                                                         (3, 5, '450'),
                                                                                         (4, 6, '30'),
                                                                                         (5, 7, '120.5');

-- 17. ЭКЗЕМПЛЯРЫ ИЗДЕЛИЙ
INSERT INTO product (product_id, product_type_id, serial_number, status, assembly_start_date) VALUES
                                                                                                  (3, 3, 'MI28-0005', 'in_assembly', '2024-03-01'),
                                                                                                  (4, 4, 'MI38-0010', 'in_assembly', '2024-04-15'),
                                                                                                  (5, 5, 'ORL10-2023', 'in_assembly', '2024-01-20'),
                                                                                                  (6, 1, 'SU35-0850', 'in_assembly', '2024-02-20'),
                                                                                                  (7, 2, 'R73-0020', 'completed', '2023-10-10');

-- 18. ТИПЫ РАБОТ (добавляем новые виды работ)
INSERT INTO work_type (work_type_id, name, description) VALUES
                                                            (3, 'Сборка лопастей', 'Сборка и балансировка винтов вертолёта'),
                                                            (4, 'Монтаж авионики', 'Установка электронных систем и кабелей'),
                                                            (5, 'Проверка герметичности', 'Проверка герметичности топливных баков');

-- 19. ПЛАН СБОРКИ ДЛЯ НОВЫХ МОДЕЛЕЙ
-- Ми-28
INSERT INTO assembly_plan (plan_step_id, product_type_id, section_id, work_type_id, step_order) VALUES
                                                                                                    (4, 3, 5, 1, 1),
                                                                                                    (5, 3, 6, 3, 2);

-- Ми-38
INSERT INTO assembly_plan (plan_step_id, product_type_id, section_id, work_type_id, step_order) VALUES
                                                                                                    (6, 4, 5, 1, 1),
                                                                                                    (7, 4, 6, 3, 2),
                                                                                                    (8, 4, 6, 5, 3);

-- Орлан-10
INSERT INTO assembly_plan (plan_step_id, product_type_id, section_id, work_type_id, step_order) VALUES
    (9, 5, 7, 4, 1);

-- Су-35 (дополнительный этап)
INSERT INTO assembly_plan (plan_step_id, product_type_id, section_id, work_type_id, step_order) VALUES
    (10, 1, 1, 4, 3);

-- 20. ПРОГРЕСС СБОРКИ
-- Ми-28 (id=3)
INSERT INTO assembly_progress (progress_id, product_id, plan_step_id, brigade_id, status, start_date) VALUES
                                                                                                          (4, 3, 4, 4, 'in_progress', '2024-03-15'),
                                                                                                          (5, 3, 5, 4, 'pending', NULL);

-- Ми-38 (id=4)
INSERT INTO assembly_progress (progress_id, product_id, plan_step_id, brigade_id, status, start_date, end_date) VALUES
                                                                                                                    (6, 4, 6, 4, 'completed', '2024-04-20', '2024-05-25'),
                                                                                                                    (7, 4, 7, 4, 'in_progress', '2024-05-26', NULL);

-- Орлан-10 (id=5)
INSERT INTO assembly_progress (progress_id, product_id, plan_step_id, brigade_id, status, start_date) VALUES
    (8, 5, 9, 5, 'in_progress', '2024-02-10');

-- Новый Су-35 (id=6)
INSERT INTO assembly_progress (progress_id, product_id, plan_step_id, brigade_id, status) VALUES
    (9, 6, 1, 1, 'pending');

-- Ракета Р-73 (id=7, completed)
INSERT INTO assembly_progress (progress_id, product_id, plan_step_id, brigade_id, status, start_date, end_date) VALUES
    (10, 7, 3, 2, 'completed', '2023-10-01', '2023-10-30');

-- 21. ЛАБОРАТОРИИ (добавляем новые лаборатории)
INSERT INTO laboratory (laboratory_id, name, location, lab_type) VALUES
                                                                     (3, 'Лаборатория виброиспытаний', 'Ангар №7', 'laboratory'),
                                                                     (4, 'Климатическая камера', 'Корпус Г', 'laboratory');

-- 22. ОБОРУДОВАНИЕ
INSERT INTO equipment (equipment_id, laboratory_id, name, equipment_type, status) VALUES
                                                                                      (3, 3, 'Вибростенд ВЭД-100', 'Вибростенд', 'operational'),
                                                                                      (4, 4, 'Камера тепла и холода', 'Климатическая камера', 'operational'),
                                                                                      (5, 1, 'Стенд лётных испытаний-2', 'Испытательный стенд', 'maintenance');

-- 23. ТИПЫ ИСПЫТАНИЙ
INSERT INTO test_type (test_type_id, name, description) VALUES
                                                            (3, 'Вибрационные испытания', 'Проверка на устойчивость к вибрациям'),
                                                            (4, 'Климатические испытания', 'Проверка работы в экстремальных температурах');

-- 24. ПЛАНЫ ИСПЫТАНИЙ ДЛЯ НОВЫХ МОДЕЛЕЙ
INSERT INTO test_plan (plan_test_id, product_type_id, laboratory_id, test_type_id, step_order) VALUES
                                                                                                   (4, 3, 3, 3, 1),   -- Ми-28 вибро
                                                                                                   (5, 3, 4, 4, 2),   -- Ми-28 климат
                                                                                                   (6, 5, 3, 3, 1),   -- Орлан-10 вибро
                                                                                                   (7, 1, 4, 4, 3);   -- Су-35 климат доп.

-- 25. ФАКТЫ ИСПЫТАНИЙ (test)
INSERT INTO test (test_id, product_id, product_type_id, plan_test_id, status, start_datetime, end_datetime) VALUES
                                                                                                                (1, 1, 1, 1, 'passed', '2024-05-01 10:00', '2024-05-05 17:00'),  -- Статика Су-35
                                                                                                                (2, 1, 1, 2, 'in_progress', '2024-05-10 09:00', NULL),           -- Лётные Су-35
                                                                                                                (3, 1, 1, 7, 'pending', NULL, NULL),                             -- Климат Су-35
                                                                                                                (4, 2, 2, 3, 'passed', '2024-04-15 08:00', '2024-04-20 16:00'),  -- Р-73
                                                                                                                (5, 3, 3, 4, 'in_progress', '2024-06-01 08:30', NULL),           -- Ми-28 вибро
                                                                                                                (6, 5, 5, 6, 'passed', '2024-04-01 09:00', '2024-04-05 18:00');  -- Орлан-10 вибро

-- 26. ОБОРУДОВАНИЕ ДЛЯ ИСПЫТАНИЙ (test_equipment)
INSERT INTO test_equipment (test_id, equipment_id) VALUES
                                                       (1, 2),   -- Су-35 статика на прессе
                                                       (2, 1),   -- Су-35 лётные на стенде
                                                       (2, 5),   -- Су-35 лётные на стенде 2
                                                       (3, 4),   -- Су-35 климат в камере
                                                       (4, 2),   -- Р-73 статика на прессе
                                                       (5, 3),   -- Ми-28 вибро на вибростенде
                                                       (6, 3);   -- Орлан-10 вибро на вибростенде

-- 27. ИСПЫТАТЕЛИ НА ИСПЫТАНИЯХ (test_tester)
INSERT INTO test_tester (test_id, tester_id) VALUES
                                                 (1, 1),   -- Су-35 статика: Испытатель 1
                                                 (2, 1),   -- Су-35 лётные: Испытатель 1
                                                 (2, 3),   -- Су-35 лётные: Испытатель 3
                                                 (3, 1),   -- Су-35 климат: Испытатель 1
                                                 (4, 1),   -- Р-73 статика: Испытатель 1
                                                 (5, 3),   -- Ми-28 вибро: Испытатель 3
                                                 (6, 2);   -- Орлан-10 вибро: Испытатель 2

-- 28. СОБЫТИЯ КАДРОВ
INSERT INTO employee_event (event_id, employee_id, event_type, event_date, from_workshop_id, to_workshop_id, notes) VALUES
                                                                                                                        (4, 4, 'transfer', '2022-05-10', 1, 2, 'Перевод из цеха 1 в цех 2'),
                                                                                                                        (5, 10, 'hire', '2021-05-15', NULL, 3, 'Приём на работу'),
                                                                                                                        (6, 12, 'hire', '2023-03-10', NULL, 4, 'Приём на работу'),
                                                                                                                        (7, 11, 'promotion', '2023-09-01', NULL, NULL, 'Повышение разряда'),
                                                                                                                        (8, 13, 'hire', '2023-06-20', NULL, 2, 'Приём в цех ракеты');

-- ============================================================
-- ОБНОВЛЕНИЕ SEQUENCES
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
SELECT setval('test_test_id_seq', (SELECT MAX(test_id) FROM test));
SELECT setval('employee_event_event_id_seq', (SELECT MAX(event_id) FROM employee_event));