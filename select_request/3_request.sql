SELECT e.employee_id,
       e.last_name         AS фамилия,
       e.first_name        AS имя,
       e.middle_name       AS отчество,
       e.employee_type     AS тип_сотрудника,
       w.name              AS цех,
       e.hire_date,
       e.dismissal_date

FROM employee e
         JOIN workshop w ON e.workshop_id = w.workshop_id
WHERE e.employee_type = :employee_type
  AND e.workshop_id = :workshop_id
  AND e.dismissal_date IS NULL
ORDER BY w.name, e.last_name;
