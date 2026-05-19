-- ============================================================
-- 3. Подтипы сотрудников должны соответствовать employee_type
-- ============================================================
CREATE OR REPLACE FUNCTION check_employee_type_match() RETURNS TRIGGER AS
$$
DECLARE
    expected_type employee_type_enum;
    actual_type   employee_type_enum;
BEGIN
    expected_type := CASE TG_TABLE_NAME
                         WHEN 'engineer' THEN 'engineer'
                         WHEN 'technologist' THEN 'technologist'
                         WHEN 'technician' THEN 'technician'
                         WHEN 'worker' THEN 'worker'
                         ELSE NULL
        END;

    SELECT employee_type INTO actual_type FROM employee WHERE employee_id = NEW.employee_id;

    IF actual_type IS DISTINCT FROM expected_type THEN
        RAISE EXCEPTION 'Тип сотрудника в таблице employee (%) не соответствует таблице %', actual_type, TG_TABLE_NAME;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_engineer_type_check
    BEFORE INSERT OR UPDATE
    ON engineer
    FOR EACH ROW
EXECUTE FUNCTION check_employee_type_match();

CREATE TRIGGER trg_technologist_type_check
    BEFORE INSERT OR UPDATE
    ON technologist
    FOR EACH ROW
EXECUTE FUNCTION check_employee_type_match();

CREATE TRIGGER trg_technician_type_check
    BEFORE INSERT OR UPDATE
    ON technician
    FOR EACH ROW
EXECUTE FUNCTION check_employee_type_match();

CREATE TRIGGER trg_worker_type_check
    BEFORE INSERT OR UPDATE
    ON worker
    FOR EACH ROW
EXECUTE FUNCTION check_employee_type_match();