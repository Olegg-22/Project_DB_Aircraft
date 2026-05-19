SELECT ap.step_order AS номер_этапа,
       wt.name       AS работа,
       s.name        AS участок,
       pgr.status    AS статус,
       pgr.start_date,
       pgr.end_date
FROM product p
         JOIN assembly_progress pgr ON pgr.product_id = p.product_id
         JOIN assembly_plan ap ON ap.plan_step_id = pgr.plan_step_id
         JOIN work_type wt ON wt.work_type_id = ap.work_type_id
         JOIN section s ON s.section_id = ap.section_id
WHERE p.product_id = :product_id
ORDER BY ap.step_order;

