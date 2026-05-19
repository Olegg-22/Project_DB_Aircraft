-- 1а. Виды изделий указанной категории в указанном цехе
SELECT pt.product_type_id,
       pt.name  AS вид_изделия,
       pc.name  AS категория,
       pgc.name AS общая_категория,
       w.name   AS цех
FROM product_type pt
         JOIN product_category pc using(category_id)
         JOIN product_general_category pgc using(general_category_id)
         JOIN workshop w using(workshop_id)
WHERE w.workshop_id = :workshop_id
  AND pc.category_id = :category_id;

-- 1б. Все виды изделий указанного цеха (без фильтра по категории)
SELECT pt.product_type_id,
       pt.name  AS вид_изделия,
       pc.name  AS категория,
       pgc.name AS общая_категория,
       w.name   AS цех
FROM product_type pt
         JOIN product_category pc ON pt.category_id = pc.category_id
         JOIN product_general_category pgc ON pc.general_category_id = pgc.general_category_id
         JOIN workshop w ON pt.workshop_id = w.workshop_id
WHERE w.workshop_id = :workshop_id;

-- 1в. Все виды изделий предприятия (без фильтров)
SELECT pt.product_type_id,
       pt.name  AS вид_изделия,
       pc.name  AS категория,
       pgc.name AS общая_категория,
       w.name   AS цех
FROM product_type pt
         JOIN product_category pc ON pt.category_id = pc.category_id
         JOIN product_general_category pgc ON pc.general_category_id = pgc.general_category_id
         JOIN workshop w ON pt.workshop_id = w.workshop_id
ORDER BY pgc.name, pc.name, pt.name;