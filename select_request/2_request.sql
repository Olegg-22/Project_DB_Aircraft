-- 2а. По цеху, отдельной категории, за период
SELECT COUNT(*) OVER () AS количество,
       p.product_id,
       p.serial_number  AS серийный_номер,
       pt.name          AS вид_изделия,
       pc.name          AS категория,
       w.name           AS цех
FROM product p
         JOIN product_type pt using (product_type_id)
         JOIN product_category pc using (category_id)
         JOIN workshop w using (workshop_id)
WHERE p.status = 'completed'
  AND p.assembly_end_date BETWEEN :date_from AND :date_to
  AND (w.workshop_id = :workshop_id OR :workshop_id IS NULL)
  AND (pc.category_id = :category_id OR :category_id IS NULL)
ORDER BY p.assembly_end_date;

-- 2б. По участку, за период
SELECT DISTINCT COUNT(*) OVER () AS количество,
                p.product_id,
                p.serial_number  AS серийный_номер,
                pt.name          AS вид_изделия,
                pc.name          AS категория,
                s.name           AS участок
FROM product p
         JOIN product_type pt using (product_type_id)
         JOIN product_category pc using (category_id)
         JOIN assembly_progress ap using (product_id)
         JOIN assembly_plan apl using (plan_step_id)
         JOIN section s using (section_id)
WHERE p.status = 'completed'
  AND s.section_id = :section_id
  AND pc.category_id = :category_id
  AND p.assembly_end_date BETWEEN :date_from AND :date_to
ORDER BY s.name;
