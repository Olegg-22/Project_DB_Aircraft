CREATE TYPE employee_type_enum AS ENUM (
    'engineer', 'technologist', 'technician', 'worker'
    );

CREATE TYPE worker_specialty_enum AS ENUM (
    'assembler', 'turner', 'locksmith', 'welder', 'other'
    );

CREATE TYPE product_status_enum AS ENUM (
    'in_assembly', 'in_testing', 'completed'
    );

CREATE TYPE assembly_step_status_enum AS ENUM (
    'pending', 'in_progress', 'completed'
    );

CREATE TYPE lab_type_enum AS ENUM (
    'laboratory', 'polygon'
    );

CREATE TYPE equipment_status_enum AS ENUM (
    'operational', 'maintenance', 'decommissioned'
    );

CREATE TYPE test_status_enum AS ENUM (
    'pending', 'in_progress', 'passed', 'failed'
    );

CREATE TYPE employee_event_type_enum AS ENUM (
    'hire', 'dismiss', 'transfer', 'promotion', 'brigade_change'
    );

CREATE TYPE attribute_type_enum AS ENUM (
    'integer', 'decimal', 'text'
    );


-- ============================================================
-- ТАБЛИЦЫ
-- ============================================================

--ЦЕХ--
CREATE TABLE workshop
(
    workshop_id SERIAL PRIMARY KEY,
    name        VARCHAR(200) NOT NULL UNIQUE,
    head_id     INTEGER -- FK - employee (ИТР) (циклическая зависимость)
);

--УЧАСТОК--
CREATE TABLE section
(
    section_id  SERIAL PRIMARY KEY,
    workshop_id INTEGER      NOT NULL, -- FK (циклическая зависимость)
    name        VARCHAR(200) NOT NULL,
    head_id     INTEGER,               -- FK - employee (ИТР)(циклическая зависимость)
    UNIQUE (workshop_id, name)
);

-- ------- Кадры -------

CREATE TABLE employee
(
    employee_id    SERIAL PRIMARY KEY,
    last_name      VARCHAR(100)       NOT NULL,
    first_name     VARCHAR(100)       NOT NULL,
    middle_name    VARCHAR(100),
    birth_date     DATE               NOT NULL,
    hire_date      DATE               NOT NULL,
    dismissal_date DATE,
    employee_type  employee_type_enum NOT NULL,
    workshop_id    INTEGER            NOT NULL, -- FK (циклическая зависимость)
    CONSTRAINT chk_employee_dates CHECK (
        hire_date > birth_date
            AND (dismissal_date IS NULL OR dismissal_date >= hire_date)
        )
);

-- Подтипы ИТР(инженерно-технический персонал)

--ИНЖЕНЕР--
CREATE TABLE engineer
(
    employee_id     INTEGER PRIMARY KEY REFERENCES employee (employee_id) ON DELETE CASCADE,
    specialization  VARCHAR(200) NOT NULL,
    academic_degree VARCHAR(100)
);

--ТЕХНОЛОГ--
CREATE TABLE technologist
(
    employee_id         INTEGER PRIMARY KEY REFERENCES employee (employee_id) ON DELETE CASCADE,
    technology_area     VARCHAR(200) NOT NULL,
    certification_level VARCHAR(100) NOT NULL
);

--ТЕХНИКИ--
CREATE TABLE technician
(
    employee_id             INTEGER PRIMARY KEY REFERENCES employee (employee_id) ON DELETE CASCADE,
    equipment_qualification VARCHAR(200) NOT NULL,
    safety_clearance_level  INTEGER      NOT NULL CHECK (safety_clearance_level BETWEEN 1 AND 5)
);

-- Бригада (создаём до worker, foreman_id ДОБАВИТЬ ПОЗЖЕ)
CREATE TABLE brigade
(
    brigade_id SERIAL PRIMARY KEY,
    name       VARCHAR(200) NOT NULL,
    section_id INTEGER      NOT NULL, -- FK (циклическая зависимость)
    foreman_id INTEGER                -- FK - worker, ДОБАВИТЬ ПОЗЖЕ
);

-- РАБОЧИЙ
CREATE TABLE worker
(
    employee_id      INTEGER PRIMARY KEY REFERENCES employee (employee_id) ON DELETE CASCADE,
    worker_specialty worker_specialty_enum NOT NULL,
    grade            INTEGER               NOT NULL CHECK (grade BETWEEN 1 AND 6),
    brigade_id       INTEGER               REFERENCES brigade (brigade_id) ON DELETE SET NULL
);

-- МАСТЕР (на участке, ИЗ ИТР)
CREATE TABLE master
(
    master_id   SERIAL PRIMARY KEY,
    employee_id INTEGER NOT NULL UNIQUE REFERENCES employee (employee_id) ON DELETE CASCADE,
    section_id  INTEGER NOT NULL REFERENCES section (section_id) ON DELETE CASCADE
);

-- ИСПЫТАТЕЛЬ
CREATE TABLE tester
(
    tester_id       SERIAL PRIMARY KEY,
    employee_id     INTEGER      NOT NULL UNIQUE REFERENCES employee (employee_id) ON DELETE CASCADE,
    qualification   VARCHAR(200) NOT NULL,
    clearance_level INTEGER      NOT NULL CHECK (clearance_level BETWEEN 1 AND 5)
);

--===================================
-- ------- ИЗДЕЛИЯ -------
--===================================

-- ОБЩАЯ КАТЕГОРИЯ (Самолёты, Ракеты, Вертолёты...)
CREATE TABLE product_general_category
(
    general_category_id SERIAL PRIMARY KEY,
    name                VARCHAR(200) NOT NULL UNIQUE
);

-- КОНКРЕТНАЯ КАТЕГОРИЯ (Гражданские самолёты, Артиллерийские ракеты...)
CREATE TABLE product_category
(
    category_id         SERIAL PRIMARY KEY,
    general_category_id INTEGER      NOT NULL REFERENCES product_general_category (general_category_id) ON DELETE RESTRICT,
    name                VARCHAR(200) NOT NULL UNIQUE
);

-- Для СПЕЦИФИЧЕСКИХ АТРИБУТОВ (описание)
CREATE TABLE category_attribute
(
    attribute_id   SERIAL PRIMARY KEY,
    category_id    INTEGER             NOT NULL REFERENCES product_category (category_id) ON DELETE CASCADE,
    attribute_name VARCHAR(200)        NOT NULL,
    attribute_type attribute_type_enum NOT NULL,
    is_required    BOOLEAN             NOT NULL DEFAULT TRUE,
    UNIQUE (category_id, attribute_name)
);

--МОДЕЛЬ/ВИД изделия (военный самолёт: Су-35)
CREATE TABLE product_type
(
    product_type_id SERIAL PRIMARY KEY,
    category_id     INTEGER      NOT NULL REFERENCES product_category (category_id) ON DELETE RESTRICT,
    name            VARCHAR(200) NOT NULL UNIQUE,
    workshop_id     INTEGER      NOT NULL REFERENCES workshop (workshop_id) ON DELETE RESTRICT
);

--Значение специфического атрибута
CREATE TABLE product_type_attribute_value
(
    product_type_id INTEGER      NOT NULL REFERENCES product_type (product_type_id) ON DELETE CASCADE,
    attribute_id    INTEGER      NOT NULL REFERENCES category_attribute (attribute_id) ON DELETE CASCADE,
    value_text      VARCHAR(500) NOT NULL,
    PRIMARY KEY (product_type_id, attribute_id)
);

--экземпляр изделия
CREATE TABLE product
(
    product_id          SERIAL PRIMARY KEY,
    product_type_id     INTEGER             NOT NULL REFERENCES product_type (product_type_id) ON DELETE RESTRICT,
    serial_number       VARCHAR(100)        NOT NULL UNIQUE,
    status              product_status_enum NOT NULL DEFAULT 'in_assembly',
    assembly_start_date DATE                NOT NULL,
    assembly_end_date   DATE,
    CONSTRAINT chk_product_dates CHECK (
        assembly_end_date IS NULL OR assembly_end_date >= assembly_start_date
        ),
    UNIQUE (product_id, product_type_id)
);

--=====================================
-- ------- План сборки -------
--=====================================

CREATE TABLE work_type
(
    work_type_id SERIAL PRIMARY KEY,
    name         VARCHAR(200) NOT NULL UNIQUE,
    description  TEXT
);

CREATE TABLE assembly_plan
(
    plan_step_id    SERIAL PRIMARY KEY,
    product_type_id INTEGER NOT NULL REFERENCES product_type (product_type_id) ON DELETE CASCADE,
    section_id      INTEGER NOT NULL REFERENCES section (section_id) ON DELETE RESTRICT,
    work_type_id    INTEGER NOT NULL REFERENCES work_type (work_type_id) ON DELETE RESTRICT,
    step_order      INTEGER NOT NULL CHECK (step_order > 0),
    UNIQUE (product_type_id, step_order)
);

CREATE TABLE assembly_progress
(
    progress_id  SERIAL PRIMARY KEY,
    product_id   INTEGER                   NOT NULL REFERENCES product (product_id) ON DELETE CASCADE,
    plan_step_id INTEGER                   NOT NULL REFERENCES assembly_plan (plan_step_id) ON DELETE RESTRICT,
    brigade_id   INTEGER                   NOT NULL REFERENCES brigade (brigade_id) ON DELETE RESTRICT,
    status       assembly_step_status_enum NOT NULL DEFAULT 'pending',
    start_date   DATE,
    end_date     DATE,
    UNIQUE (product_id, plan_step_id),
    CONSTRAINT chk_progress_dates CHECK (
        (start_date IS NULL AND end_date IS NULL AND status = 'pending')
            OR (start_date IS NOT NULL AND end_date IS NULL AND status = 'in_progress')
            OR (start_date IS NOT NULL AND end_date IS NOT NULL AND end_date >= start_date AND status = 'completed')
        )
);

--=====================================
-- ------- Испытания -------
--=====================================

CREATE TABLE laboratory
(
    laboratory_id SERIAL PRIMARY KEY,
    name          VARCHAR(200)  NOT NULL UNIQUE,
    location      VARCHAR(300)  NOT NULL,
    lab_type      lab_type_enum NOT NULL
);

CREATE TABLE equipment
(
    equipment_id   SERIAL PRIMARY KEY,
    laboratory_id  INTEGER               NOT NULL REFERENCES laboratory (laboratory_id) ON DELETE CASCADE,
    name           VARCHAR(200)          NOT NULL,
    equipment_type VARCHAR(200)          NOT NULL,
    status         equipment_status_enum NOT NULL DEFAULT 'operational'
);

-- СПРАВОЧНИК ТИПОВ ИСПЫТАНИЙ (аналог work_type)
CREATE TABLE test_type
(
    test_type_id SERIAL PRIMARY KEY,
    name         VARCHAR(200) NOT NULL UNIQUE,
    description  TEXT
);

-- ПЛАН ИСПЫТАНИЙ - шаблон для вида изделия (аналог assembly_plan)
CREATE TABLE test_plan
(
    plan_test_id    SERIAL PRIMARY KEY,
    product_type_id INTEGER NOT NULL REFERENCES product_type (product_type_id) ON DELETE CASCADE,
    laboratory_id   INTEGER NOT NULL REFERENCES laboratory (laboratory_id) ON DELETE RESTRICT,
    test_type_id    INTEGER NOT NULL REFERENCES test_type (test_type_id) ON DELETE RESTRICT,
    step_order      INTEGER NOT NULL CHECK (step_order > 0),
    UNIQUE (product_type_id, step_order),
    UNIQUE (plan_test_id, product_type_id)
);

-- ФАКТ ВЫПОЛНЕНИЯ ИСПЫТАНИЯ (аналог assembly_progress)
CREATE TABLE test
(
    test_id         SERIAL PRIMARY KEY,
    product_id      INTEGER          NOT NULL,
    product_type_id INTEGER          NOT NULL,
    plan_test_id    INTEGER          NOT NULL,
    status          test_status_enum NOT NULL DEFAULT 'pending',
    start_datetime  TIMESTAMP,
    end_datetime    TIMESTAMP,
    UNIQUE (product_id, plan_test_id),
    CONSTRAINT chk_test_dates CHECK (
        (start_datetime IS NULL AND end_datetime IS NULL AND status = 'pending')
            OR (start_datetime IS NOT NULL AND end_datetime IS NULL AND status = 'in_progress')
            OR (start_datetime IS NOT NULL AND end_datetime IS NOT NULL AND end_datetime > start_datetime
            AND status IN ('passed', 'failed'))
        ),

    CONSTRAINT fk_test_product
        FOREIGN KEY (product_id, product_type_id)
            REFERENCES product (product_id, product_type_id)
            ON DELETE CASCADE,
    CONSTRAINT fk_test_plan
        FOREIGN KEY (plan_test_id, product_type_id)
            REFERENCES test_plan (plan_test_id, product_type_id)
            ON DELETE RESTRICT
);

-- Нужна проверка для пересечения испытаний в одной лаборатории

CREATE TABLE test_equipment
(
    test_id      INTEGER NOT NULL REFERENCES test (test_id) ON DELETE CASCADE,
    equipment_id INTEGER NOT NULL REFERENCES equipment (equipment_id) ON DELETE RESTRICT,
    PRIMARY KEY (test_id, equipment_id)
);

CREATE TABLE test_tester
(
    test_id   INTEGER NOT NULL REFERENCES test (test_id) ON DELETE CASCADE,
    tester_id INTEGER NOT NULL REFERENCES tester (tester_id) ON DELETE RESTRICT,
    PRIMARY KEY (test_id, tester_id)
);

--=====================================
-- ------- Учёт движения кадров -------
--=====================================

CREATE TABLE employee_event
(
    event_id         SERIAL PRIMARY KEY,
    employee_id      INTEGER                  NOT NULL REFERENCES employee (employee_id) ON DELETE CASCADE,
    event_type       employee_event_type_enum NOT NULL,
    event_date       DATE                     NOT NULL,
    from_workshop_id INTEGER                  REFERENCES workshop (workshop_id) ON DELETE SET NULL,
    to_workshop_id   INTEGER                  REFERENCES workshop (workshop_id) ON DELETE SET NULL,
    from_section_id  INTEGER                  REFERENCES section (section_id) ON DELETE SET NULL,
    to_section_id    INTEGER                  REFERENCES section (section_id) ON DELETE SET NULL,
    notes            TEXT
);


-- ============================================================
-- (циклическая зависимость)
-- ============================================================

-- Начальник цеха - сотрудник ИТР
ALTER TABLE workshop
    ADD CONSTRAINT fk_workshop_head
        FOREIGN KEY (head_id) REFERENCES employee (employee_id)
            ON DELETE SET NULL;

-- Участок - Цех
ALTER TABLE section
    ADD CONSTRAINT fk_section_workshop
        FOREIGN KEY (workshop_id) REFERENCES workshop (workshop_id)
            ON DELETE CASCADE;

-- Начальник участка - сотрудник ИТР
ALTER TABLE section
    ADD CONSTRAINT fk_section_head
        FOREIGN KEY (head_id) REFERENCES employee (employee_id)
            ON DELETE SET NULL;

-- Бригада - Участок
ALTER TABLE brigade
    ADD CONSTRAINT fk_brigade_section
        FOREIGN KEY (section_id) REFERENCES section (section_id)
            ON DELETE CASCADE;

-- Бригадир - рабочий
ALTER TABLE brigade
    ADD CONSTRAINT fk_brigade_foreman
        FOREIGN KEY (foreman_id) REFERENCES worker (employee_id)
            ON DELETE SET NULL;

-- Сотрудник - цех
ALTER TABLE employee
    ADD CONSTRAINT fk_employee_workshop
        FOREIGN KEY (workshop_id) REFERENCES workshop (workshop_id)
            ON DELETE RESTRICT;



ALTER TABLE assembly_plan
    ADD CONSTRAINT uq_assembly_plan_step_type
        UNIQUE (plan_step_id, product_type_id);

ALTER TABLE assembly_progress
    ADD COLUMN product_type_id INTEGER;
ALTER TABLE assembly_progress
    ALTER COLUMN product_type_id SET NOT NULL;

ALTER TABLE assembly_progress
    ADD CONSTRAINT fk_assembly_progress_product
        FOREIGN KEY (product_id, product_type_id)
            REFERENCES product (product_id, product_type_id)
            ON DELETE CASCADE;

ALTER TABLE assembly_progress
    ADD CONSTRAINT fk_assembly_progress_plan
        FOREIGN KEY (plan_step_id, product_type_id)
            REFERENCES assembly_plan (plan_step_id, product_type_id)
            ON DELETE RESTRICT;