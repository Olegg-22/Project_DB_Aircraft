-- ============================================================
-- 7. Этапы сборки должны выполняться в заданном порядке
-- ============================================================

CREATE OR REPLACE FUNCTION check_assembly_progress_order()
    RETURNS TRIGGER AS
$$
DECLARE
    current_step_order    INTEGER;
    incomplete_prev_steps INTEGER;
BEGIN
    IF NEW.status IN ('in_progress', 'completed') THEN

        SELECT ap.step_order
        INTO current_step_order
        FROM assembly_plan ap
        WHERE ap.plan_step_id = NEW.plan_step_id
          AND ap.product_type_id = NEW.product_type_id;

        IF current_step_order IS NULL THEN
            RAISE EXCEPTION
                'План сборки plan_step_id=% для product_type_id=% не найден',
                NEW.plan_step_id, NEW.product_type_id;
        END IF;

        -- Проверяем, что все предыдущие этапы завершены
        SELECT COUNT(*)
        INTO incomplete_prev_steps
        FROM assembly_plan prev_ap
                 LEFT JOIN assembly_progress prev_progress
                           ON prev_progress.product_id = NEW.product_id
                               AND prev_progress.product_type_id = NEW.product_type_id
                               AND prev_progress.plan_step_id = prev_ap.plan_step_id
                               AND prev_progress.status = 'completed'
        WHERE prev_ap.product_type_id = NEW.product_type_id
          AND prev_ap.step_order < current_step_order
          AND prev_progress.progress_id IS NULL;

        IF incomplete_prev_steps > 0 THEN
            RAISE EXCEPTION 'Нельзя начать/завершить этап сборки №%, пока не завершены предыдущие этапы (незавершённых: %)',
                current_step_order, incomplete_prev_steps;
        END IF;
    END IF;

    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_assembly_progress_order_check
    BEFORE INSERT OR UPDATE
    ON assembly_progress
    FOR EACH ROW
EXECUTE FUNCTION check_assembly_progress_order();
