SELECT ws.name               AS цех,
       s.name                AS участок,
       pc.name               AS категория,
       pt.name               AS тип_изделия,
       p.product_id          AS id_изделия,
       p.serial_number       AS серийный_номер,
       p.status              AS статус_изделия,
       apl.step_order        AS номер_этапа,
       wt.name               AS текущая_работа,
       p.assembly_start_date AS дата_начала_работы
FROM product p
         JOIN product_type pt USING (product_type_id)
         JOIN product_category pc ON pc.category_id = pt.category_id
         JOIN assembly_progress apr USING (product_id)
         JOIN assembly_plan apl USING (product_type_id)
         JOIN work_type wt ON wt.work_type_id = apl.work_type_id
         JOIN section s ON s.section_id = apl.section_id
         JOIN workshop ws ON ws.workshop_id = s.workshop_id
WHERE p.status = 'in_assembly'
  AND apr.status = 'in_progress'
  AND (:workshop_id IS NULL OR ws.workshop_id = :workshop_id)
  AND (:section_id IS NULL OR s.section_id = :section_id)
  AND ((:workshop_id IS NULL AND :section_id IS NOT NULL) OR (:section_id IS NULL AND :workshop_id IS NOT NULL))
  AND (:category_id IS NULL OR pc.category_id = :category_id)
ORDER BY s.name, pc.name, pt.name, p.serial_number, apl.step_order;
