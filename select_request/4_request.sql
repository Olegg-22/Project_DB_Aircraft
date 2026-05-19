-- 4а. Участки указанного цеха и их начальники
SELECT s.section_id,
       COUNT(s.section_id) OVER () AS количество_участков,
       s.name                      AS участок,
       w.name                      AS цех,
       e.last_name                 AS фамилия_начальника,
       e.first_name                AS имя_начальника,
       e.middle_name               AS отчество_начальника,
       e.employee_type             AS тип_сотрудника
FROM section s
         JOIN workshop w ON s.workshop_id = w.workshop_id
         LEFT JOIN employee e ON s.head_id = e.employee_id
WHERE w.workshop_id = :workshop_id
ORDER BY s.name;

-- 4б. Все участки предприятия с начальниками + количество
SELECT COUNT(*) OVER () AS всего_участков,
       s.section_id,
       s.name           AS участок,
       w.name           AS цех,
       e.last_name      AS фамилия_начальника,
       e.first_name     AS имя_начальника
FROM section s
         JOIN workshop w ON s.workshop_id = w.workshop_id
         LEFT JOIN employee e ON s.head_id = e.employee_id
ORDER BY w.name, s.name;