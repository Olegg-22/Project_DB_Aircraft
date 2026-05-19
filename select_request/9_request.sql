SELECT b.name             AS название_бригады,
       apl.step_order     AS номер_этапа,
       wt.name            AS работа,
       apr.status         AS статус_этапа,
       e.last_name        AS фамилия,
       e.first_name       AS имя,
       e.middle_name      AS отчество,
       w.worker_specialty AS специальность,
       w.grade            AS разряд
FROM product p
         JOIN assembly_progress apr ON apr.product_id = p.product_id
         JOIN assembly_plan apl ON apl.plan_step_id = apr.plan_step_id
         JOIN work_type wt ON wt.work_type_id = apl.work_type_id
         JOIN brigade b ON b.brigade_id = apr.brigade_id
         JOIN worker w ON w.brigade_id = b.brigade_id
         JOIN employee e ON e.employee_id = w.employee_id
WHERE p.product_id = :product_id
ORDER BY b.name, apl.step_order, e.last_name;