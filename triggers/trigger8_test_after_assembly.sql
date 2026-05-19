-- ============================================================
-- Испытания могут начаться только после завершения сборки изделия
-- ============================================================

CREATE OR REPLACE FUNCTION check_test_after_assembly_completed()
    RETURNS TRIGGER AS
$$
DECLARE
    total_assembly_steps      INTEGER;
    incomplete_assembly_steps INTEGER;
BEGIN
    IF NEW.status IN ('in_progress', 'passed', 'failed') THEN

        SELECT COUNT(*)
        INTO total_assembly_steps
        FROM assembly_plan ap
        WHERE ap.product_type_id = NEW.product_type_id;

        IF total_assembly_steps = 0 THEN
            RAISE EXCEPTION
                'Нельзя начать испытания изделия product_id=%, так как для product_type_id=% отсутствует план сборки',
                NEW.product_id, NEW.product_type_id;
        END IF;

        -- Проверяем, что все этапы сборки изделия завершены
        SELECT COUNT(*)
        INTO incomplete_assembly_steps
        FROM assembly_plan ap
        WHERE ap.product_type_id = NEW.product_type_id
          AND NOT EXISTS (SELECT 1
                          FROM assembly_progress apr
                          WHERE apr.product_id = NEW.product_id
                            AND apr.product_type_id = NEW.product_type_id
                            AND apr.plan_step_id = ap.plan_step_id
                            AND apr.status = 'completed');

        IF incomplete_assembly_steps > 0 THEN
            RAISE EXCEPTION
                'Нельзя начать испытания изделия product_id=%, так как сборка не завершена. Незавершённых этапов сборки: %',
                NEW.product_id, incomplete_assembly_steps;
        END IF;

    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_test_after_assembly_completed_check
    BEFORE INSERT OR UPDATE
    ON test
    FOR EACH ROW
EXECUTE FUNCTION check_test_after_assembly_completed();