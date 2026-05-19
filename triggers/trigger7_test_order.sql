-- ============================================================
-- Этапы испытаний должны выполняться в заданном порядке
-- ============================================================

CREATE OR REPLACE FUNCTION check_test_order()
    RETURNS TRIGGER AS
$$
DECLARE
    current_step_order    INTEGER;
    incomplete_prev_tests INTEGER;
BEGIN
    IF NEW.status IN ('in_progress', 'passed', 'failed') THEN

        SELECT tp.step_order
        INTO current_step_order
        FROM test_plan tp
        WHERE tp.plan_test_id = NEW.plan_test_id
          AND tp.product_type_id = NEW.product_type_id;

        IF current_step_order IS NULL THEN
            RAISE EXCEPTION
                'План испытаний plan_test_id=% для product_type_id=% не найден',
                NEW.plan_test_id, NEW.product_type_id;
        END IF;

        SELECT COUNT(*)
        INTO incomplete_prev_tests
        FROM test_plan prev_tp
        WHERE prev_tp.product_type_id = NEW.product_type_id
          AND prev_tp.step_order < current_step_order
          AND NOT EXISTS (SELECT 1
                          FROM test prev_test
                          WHERE prev_test.product_id = NEW.product_id
                            AND prev_test.product_type_id = NEW.product_type_id
                            AND prev_test.plan_test_id = prev_tp.plan_test_id
                            AND prev_test.status = 'passed');

        IF incomplete_prev_tests > 0 THEN
            RAISE EXCEPTION
                'Нельзя начать/завершить этап испытаний №%, пока не пройдены предыдущие этапы. Непройденных предыдущих этапов: %',
                current_step_order, incomplete_prev_tests;
        END IF;

    END IF;

    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_test_order_check
    BEFORE INSERT OR UPDATE
    ON test
    FOR EACH ROW
EXECUTE FUNCTION check_test_order();