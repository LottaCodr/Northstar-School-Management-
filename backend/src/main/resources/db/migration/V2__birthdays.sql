-- Birthday automation: optional date of birth on students and staff.
-- Nullable PII; cleared on GDPR erasure (students) via the application layer.

alter table students      add column date_of_birth date;
alter table staff_members add column date_of_birth date;
