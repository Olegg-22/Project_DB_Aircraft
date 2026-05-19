SELECT b.name               AS название_бригады,
       COUNT(*) OVER (PARTITION BY b.brigade_id) AS количество_рабочих,
       e.last_name          AS фамилия,
       e.first_name         AS имя,
       e.middle_name        AS отчество,
       w.worker_specialty   AS специальность
FROM worker w
         JOIN employee e ON e.employee_id = w.employee_id
         JOIN brigade b ON b.brigade_id = w.brigade_id
         JOIN section s ON s.section_id = b.section_id
WHERE s.section_id = :section_id
ORDER BY b.name;

SELECT b.name               AS название_бригады,
       s.name               AS участок_бригады,
       COUNT(*) OVER (PARTITION BY b.brigade_id) AS количество_рабочих,
       e.last_name          AS фамилия,
       e.first_name         AS имя,
       e.middle_name        AS отчество,
       w.worker_specialty   AS специальность
FROM worker w
         JOIN employee e ON e.employee_id = w.employee_id
         JOIN brigade b ON b.brigade_id = w.brigade_id
         JOIN section s ON s.section_id = b.section_id
WHERE e.workshop_id = :worshop_id
ORDER BY b.name;

