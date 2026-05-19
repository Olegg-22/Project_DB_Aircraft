SELECT DISTINCT pc.name          AS категория,
                pt.name          AS тип_изделия,
                p.serial_number  AS серийный_номер,
                t.status         AS статус_испытания,
                t.start_datetime AS начало,
                t.end_datetime   AS окончание,
                l.name           AS лаборатория
FROM test t
         JOIN test_plan tp ON tp.plan_test_id = t.plan_test_id
         JOIN laboratory l ON l.laboratory_id = tp.laboratory_id
         JOIN product p ON p.product_id = t.product_id
         JOIN product_type pt ON pt.product_type_id = p.product_type_id
         JOIN product_category pc ON pc.category_id = pt.category_id
WHERE l.laboratory_id = :laboratory_id
  AND t.status IN ('in_progress', 'passed', 'failed')
  AND t.start_datetime <= :period_end
  AND (t.end_datetime IS NULL OR t.end_datetime >= :period_start)

  AND (:category_id IS NULL OR pc.category_id = :category_id)
GROUP BY pc.name, pt.name, p.product_id, p.serial_number, p.status, l.name
ORDER BY категория, тип_изделия;