SELECT
    e.equipment_id           AS id_оборудования,
    e.name                   AS название_оборудования,
    e.equipment_type         AS тип_оборудования,
    e.status                AS статус_оборудования,
    COUNT(DISTINCT t.test_id) AS кол_во_использований,
    COUNT(DISTINCT p.product_id) AS кол_во_разных_изделий
FROM test t
         JOIN test_equipment te ON te.test_id = t.test_id
         JOIN equipment e ON e.equipment_id = te.equipment_id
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
  AND (:product_serial IS NULL OR p.serial_number = :product_serial)
GROUP BY e.equipment_id, e.name, e.equipment_type, e.status
ORDER BY e.name, кол_во_использований;