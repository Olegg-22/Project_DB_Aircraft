-- ============================================================
-- 1. Начальник цеха и начальник участка и мастер должны быть из ИТР
-- ============================================================
CREATE OR REPLACE FUNCTION check_head_is_itr() RETURNS TRIGGER AS
$$
BEGIN
    IF NEW.head_id IS NOT NULL THEN
        IF NOT EXISTS (SELECT 1
                       FROM employee
                       WHERE employee_id = NEW.head_id
                         AND employee_type IN ('engineer', 'technologist', 'technician')) THEN
            RAISE EXCEPTION 'Начальник цеха/участка должен быть из ИТР (инженер, технолог или техник).';
        END IF;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_workshop_head_check
    BEFORE INSERT OR UPDATE
    ON workshop
    FOR EACH ROW
EXECUTE FUNCTION check_head_is_itr();

CREATE TRIGGER trg_section_head_check
    BEFORE INSERT OR UPDATE
    ON section
    FOR EACH ROW
EXECUTE FUNCTION check_head_is_itr();

CREATE OR REPLACE FUNCTION check_master_is_itr() RETURNS TRIGGER AS
$$
BEGIN
    IF NOT EXISTS (SELECT 1
                   FROM employee
                   WHERE employee_id = NEW.employee_id
                     AND employee_type IN ('engineer', 'technologist', 'technician')) THEN
        RAISE EXCEPTION 'Мастер должен быть из ИТР (инженер, технолог или техник).';
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_master_check
    BEFORE INSERT OR UPDATE
    ON master
    FOR EACH ROW
EXECUTE FUNCTION check_master_is_itr();

-- Проверка при изменении типа сотрудника (не должен быть начальником или мастером)
CREATE OR REPLACE FUNCTION check_employee_type_change()
    RETURNS TRIGGER AS
$$
BEGIN
    IF NEW.employee_type = 'worker' AND (OLD.employee_type IS NULL OR OLD.employee_type != 'worker') THEN
        -- не является начальником цеха
        IF EXISTS (SELECT 1 FROM workshop WHERE head_id = NEW.employee_id) THEN
            RAISE EXCEPTION 'Нельзя изменить тип сотрудника на "рабочий", так как он является начальником цеха';
        END IF;
        -- не является начальником участка
        IF EXISTS (SELECT 1 FROM section WHERE head_id = NEW.employee_id) THEN
            RAISE EXCEPTION 'Нельзя изменить тип сотрудника на "рабочий", так как он является начальником участка';
        END IF;
        -- не является мастером
        IF EXISTS (SELECT 1 FROM master WHERE employee_id = NEW.employee_id) THEN
            RAISE EXCEPTION 'Нельзя изменить тип сотрудника на "рабочий", так как он является мастером';
        END IF;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_employee_type_change_check
    BEFORE UPDATE OF employee_type
    ON employee
    FOR EACH ROW
    WHEN (OLD.employee_type IS DISTINCT FROM NEW.employee_type)
EXECUTE FUNCTION check_employee_type_change();
