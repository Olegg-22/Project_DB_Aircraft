-- ============================================================
-- 6. Оборудование испытания принадлежит лаборатории испытания
-- ============================================================

CREATE OR REPLACE FUNCTION check_test_equipment_laboratory()
    RETURNS TRIGGER AS
$$
DECLARE
    test_lab_id      INTEGER;
    equipment_lab_id INTEGER;
BEGIN
    -- Получаем laboratory_id из теста
    SELECT tp.laboratory_id
    INTO test_lab_id
    FROM test t
             JOIN test_plan tp ON t.plan_test_id = tp.plan_test_id
    WHERE t.test_id = NEW.test_id;

    -- Получаем laboratory_id из оборудования
    SELECT laboratory_id
    INTO equipment_lab_id
    FROM equipment
    WHERE equipment_id = NEW.equipment_id;

    -- Проверки существования
    IF test_lab_id IS NULL THEN
        RAISE EXCEPTION 'Испытание (test_id=%) не найдено или не связано с лабораторией', NEW.test_id;
    END IF;

    IF equipment_lab_id IS NULL THEN
        RAISE EXCEPTION 'Оборудование (equipment_id=%) не найдено', NEW.equipment_id;
    END IF;

    -- Проверяем совпадение
    IF test_lab_id != equipment_lab_id THEN
        RAISE EXCEPTION 'Оборудование (equipment_id=%) принадлежит лаборатории %, а испытание проводится в лаборатории %',
            NEW.equipment_id, equipment_lab_id, test_lab_id;
    END IF;

    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_test_equipment_laboratory_check
    BEFORE INSERT OR UPDATE
    ON test_equipment
    FOR EACH ROW
EXECUTE FUNCTION check_test_equipment_laboratory();
