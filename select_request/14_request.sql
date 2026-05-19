WITH distint_products AS (SELECT DISTINCT ws.name               AS цех,
                                          pc.name               AS категория,
                                          pt.name               AS тип_изделия,
                                          p.product_id          AS id_изделия,
                                          p.serial_number       AS серийный_номер,
                                          p.assembly_start_date AS дата_начала_сборки
                          FROM product p
                                   JOIN product_type pt ON pt.product_type_id = p.product_type_id
                                   JOIN product_category pc ON pc.category_id = pt.category_id
                                   JOIN assembly_progress apr ON apr.product_id = p.product_id
                                   JOIN assembly_plan apl ON apl.plan_step_id = apr.plan_step_id
                                   JOIN section s ON s.section_id = apl.section_id
                                   JOIN workshop ws ON ws.workshop_id = s.workshop_id
                          WHERE p.status = 'in_assembly'
                            AND apr.status = 'in_progress'
                            AND (:workshop_id IS NULL OR ws.workshop_id = :workshop_id)
                            AND (:section_id IS NULL OR s.section_id = :section_id)
                            AND (:category_id IS NULL OR pc.category_id = :category_id))

SELECT COUNT(*) OVER () AS всего_изделий,
       цех,
       категория,
       тип_изделия,
       id_изделия,
       серийный_номер,
       дата_начала_сборки
FROM distint_products
ORDER BY категория, тип_изделия, серийный_номер;