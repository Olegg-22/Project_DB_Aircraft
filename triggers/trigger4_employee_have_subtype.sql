-- ============================================================
-- 5. У сотрудника должна быть запись в одной из подтиповых таблиц
-- ============================================================

-- Запрет удаления подтипа для активного сотрудника
CREATE OR REPLACE FUNCTION check_employee_subtype_delete()
    RETURNS TRIGGER AS
$$
BEGIN
    IF EXISTS (SELECT 1
               FROM employee
               WHERE employee_id = OLD.employee_id
                 AND dismissal_date IS NULL) THEN
        RAISE EXCEPTION 'Нельзя удалить подтип активного сотрудника (employee_id=%). Сначала уволите сотрудника.', OLD.employee_id;
    END IF;
    RETURN OLD;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_worker_delete_check
    BEFORE DELETE
    ON worker
    FOR EACH ROW
EXECUTE FUNCTION check_employee_subtype_delete();

CREATE TRIGGER trg_engineer_delete_check
    BEFORE DELETE
    ON engineer
    FOR EACH ROW
EXECUTE FUNCTION check_employee_subtype_delete();

CREATE TRIGGER trg_technologist_delete_check
    BEFORE DELETE
    ON technologist
    FOR EACH ROW
EXECUTE FUNCTION check_employee_subtype_delete();

CREATE TRIGGER trg_technician_delete_check
    BEFORE DELETE
    ON technician
    FOR EACH ROW
EXECUTE FUNCTION check_employee_subtype_delete();

-- Проверка наличия подтипа при обновлении сотрудника
CREATE OR REPLACE FUNCTION check_employee_has_subtype()
    RETURNS TRIGGER AS
$$
BEGIN
    -- Проверяем только для активных сотрудников
    IF NEW.dismissal_date IS NULL THEN
        CASE NEW.employee_type
            WHEN 'worker' THEN IF NOT EXISTS (SELECT 1 FROM worker WHERE employee_id = NEW.employee_id) THEN
                RAISE EXCEPTION 'Для сотрудника типа "worker" должна существовать запись в таблице worker';
            END IF;
            WHEN 'engineer' THEN IF NOT EXISTS (SELECT 1 FROM engineer WHERE employee_id = NEW.employee_id) THEN
                RAISE EXCEPTION 'Для сотрудника типа "engineer" должна существовать запись в таблице engineer';
            END IF;
            WHEN 'technologist' THEN IF NOT EXISTS (SELECT 1 FROM technologist WHERE employee_id = NEW.employee_id) THEN
                RAISE EXCEPTION 'Для сотрудника типа "technologist" должна существовать запись в таблице technologist';
            END IF;
            WHEN 'technician' THEN IF NOT EXISTS (SELECT 1 FROM technician WHERE employee_id = NEW.employee_id) THEN
                RAISE EXCEPTION 'Для сотрудника типа "technician" должна существовать запись в таблице technician';
            END IF;
            END CASE;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE CONSTRAINT TRIGGER trg_employee_has_subtype_check
    AFTER INSERT OR UPDATE
    ON employee
    DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW
    WHEN (NEW.dismissal_date IS NULL)
EXECUTE FUNCTION check_employee_has_subtype();
