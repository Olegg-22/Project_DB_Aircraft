SELECT
    w.name          AS цех,
    s.name          AS участок,
    e.last_name     AS фамилия,
    e.first_name    AS имя,
    e.hire_date     AS дата_приёма
FROM master m
         JOIN employee e ON e.employee_id = m.employee_id
         JOIN section s ON s.section_id = m.section_id
         JOIN workshop w ON w.workshop_id = s.workshop_id
WHERE s.section_id = :section_id
ORDER BY e.last_name, e.first_name, e.middle_name;

SELECT
    w.name          AS цех,
    s.name          AS участок,
    e.last_name     AS фамилия,
    e.first_name    AS имя,
    e.hire_date     AS дата_приёма
FROM master m
         JOIN employee e ON e.employee_id = m.employee_id
         JOIN section s ON s.section_id = m.section_id
         JOIN workshop w ON w.workshop_id = s.workshop_id
WHERE w.workshop_id = :workshop_id
ORDER BY s.name, e.last_name, e.first_name, e.middle_name;