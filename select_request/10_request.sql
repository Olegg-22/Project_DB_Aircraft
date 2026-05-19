SELECT l.name           AS лаборатория,
       tt.name          AS испытание,
       tp.step_order    AS этап,
       t.status         AS статус_испытания,
       t.start_datetime AS начало,
       t.end_datetime   AS окончание
FROM test t
         JOIN product p USING (product_id)
         JOIN test_plan tp ON tp.plan_test_id = t.plan_test_id
         JOIN laboratory l ON l.laboratory_id = tp.laboratory_id
         JOIN test_type tt ON tt.test_type_id = tp.test_type_id
WHERE p.product_id = :product_id
  AND t.status IN ('in_progress', 'passed', 'failed')
ORDER BY l.name, tp.step_order;