-- ============================================================
-- 5. Атрибут в product_type_attribute_value принадлежит категории вида изделия
-- ============================================================

CREATE OR REPLACE FUNCTION check_product_type_attribute()
    RETURNS TRIGGER AS
$$
DECLARE
    v_product_category_id   INTEGER;
    v_attribute_category_id INTEGER;
BEGIN
    -- Получаем category_id для product_type
    SELECT category_id
    INTO v_product_category_id
    FROM product_type
    WHERE product_type_id = NEW.product_type_id;

    -- Получаем category_id для attribute
    SELECT category_id
    INTO v_attribute_category_id
    FROM category_attribute
    WHERE attribute_id = NEW.attribute_id;

    -- Проверяем совпадение
    IF v_product_category_id IS NULL THEN
        RAISE EXCEPTION 'Вид изделия (product_type_id=%) не найден', NEW.product_type_id;
    END IF;

    IF v_attribute_category_id IS NULL THEN
        RAISE EXCEPTION 'Атрибут (attribute_id=%) не найден', NEW.attribute_id;
    END IF;

    IF v_product_category_id != v_attribute_category_id THEN
        RAISE EXCEPTION 'Атрибут (attribute_id=%) не принадлежит категории вида изделия (product_type_id=%). Категории: % и %',
            NEW.attribute_id, NEW.product_type_id, v_attribute_category_id, v_product_category_id;
    END IF;

    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_product_type_attribute_check
    BEFORE INSERT OR UPDATE
    ON product_type_attribute_value
    FOR EACH ROW
EXECUTE FUNCTION check_product_type_attribute();