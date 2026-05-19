-- ============================================================
-- 2. БРИГАДИР ДОЛЖЕН СОСТОЯТЬ В ТОЙ ЖЕ БРИГАДЕ
-- ============================================================
-- Проверка при назначении бригадира
CREATE OR REPLACE FUNCTION check_brigade_foreman()
    RETURNS TRIGGER AS
$$
BEGIN
    IF NEW.foreman_id IS NOT NULL THEN
        IF NOT EXISTS (SELECT 1
                       FROM worker
                       WHERE employee_id = NEW.foreman_id
                         AND (brigade_id = NEW.brigade_id OR brigade_id IS NULL)) THEN
            RAISE EXCEPTION 'Бригадир должен состоять в той же бригаде (brigade_id=%), которой руководит', NEW.brigade_id;
        END IF;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_brigade_foreman_check
    BEFORE INSERT OR UPDATE OF foreman_id
    ON brigade
    FOR EACH ROW
EXECUTE FUNCTION check_brigade_foreman();

-- Проверка при изменении бригады рабочего
CREATE OR REPLACE FUNCTION check_worker_brigade_change()
    RETURNS TRIGGER AS
$$
BEGIN
    -- является ли рабочий бригадиром какой-либо бригады
    IF EXISTS (SELECT 1
               FROM brigade
               WHERE foreman_id = NEW.employee_id
                 AND brigade_id != COALESCE(NEW.brigade_id, -1)) THEN
        RAISE EXCEPTION 'Нельзя изменить бригаду рабочего (employee_id=%), так как он является бригадиром другой бригады', NEW.employee_id;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_worker_brigade_change_check
    BEFORE UPDATE OF brigade_id
    ON worker
    FOR EACH ROW
    WHEN (OLD.brigade_id IS DISTINCT FROM NEW.brigade_id)
EXECUTE FUNCTION check_worker_brigade_change();