SELECT DISTINCT pc.name                   AS категория_изделия,
                e.employee_id             AS id_сотрудника,
                e.last_name               AS фамилия,
                e.first_name              AS имя,
                e.middle_name             AS отчество,
                tr.qualification          AS квалификация,
                tr.clearance_level        AS уровень_допуска,
                COUNT(DISTINCT t.test_id) AS кол_во_испытаний
FROM test t
         JOIN test_tester ttst ON ttst.test_id = t.test_id
         JOIN tester tr ON tr.tester_id = ttst.tester_id
         JOIN employee e ON e.employee_id = tr.employee_id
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
GROUP BY l.name, pc.name, e.employee_id, e.last_name, e.first_name, e.middle_name, tr.qualification, tr.clearance_level
ORDER BY l.name, e.last_name;