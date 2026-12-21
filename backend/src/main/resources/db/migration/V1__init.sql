-- Northstar School Management — initial PostgreSQL schema (Flyway baseline).
-- Mirrors the JPA entity mappings; Hibernate runs with ddl-auto=validate against this.

-- ============ Identity & access ============
create table app_users (
    id            uuid primary key,
    username      varchar(64)  not null,
    password_hash varchar(100) not null,
    display_name  varchar(120) not null,
    role          varchar(16)  not null,
    mfa_enabled   boolean      not null default false,
    totp_secret   varchar(64),
    created_at    timestamp with time zone not null
);
create unique index idx_app_user_username on app_users (username);

-- ============ Students & guardians ============
create table students (
    id             uuid primary key,
    student_number varchar(32)  not null,
    first_name     varchar(80)  not null,
    last_name      varchar(80)  not null,
    email          varchar(120) not null,
    grade          varchar(32)  not null,
    class_name     varchar(32)  not null,
    status         varchar(16)  not null,
    username       varchar(64)  unique,      -- bound login for the student portal
    erased_at      timestamp with time zone, -- GDPR erasure marker
    created_at     timestamp with time zone not null
);
create unique index idx_student_number on students (student_number);
create index idx_student_name on students (last_name, first_name);

create table guardians (
    id           uuid primary key,
    full_name    varchar(160) not null,
    relationship varchar(40)  not null,
    email        varchar(120) not null,
    phone        varchar(40),
    username     varchar(64) unique,        -- bound login for the parent portal
    created_at   timestamp with time zone not null
);

create table guardian_students (
    guardian_id uuid not null references guardians (id) on delete cascade,
    student_id  uuid not null,
    primary key (guardian_id, student_id)
);

-- ============ Staff ============
create table staff_members (
    id           uuid primary key,
    staff_number varchar(32)  not null,
    first_name   varchar(80)  not null,
    last_name    varchar(80)  not null,
    email        varchar(120) not null,
    title        varchar(80)  not null,
    department   varchar(80),
    hired_on     date,
    status       varchar(16)  not null,
    created_at   timestamp with time zone not null
);
create unique index idx_staff_number on staff_members (staff_number);

-- ============ Academics ============
create table academic_years (
    id         uuid primary key,
    name       varchar(32) not null,
    start_date date        not null,
    end_date   date        not null,
    is_current boolean     not null
);
create unique index idx_academic_year_name on academic_years (name);

create table subjects (
    id    uuid primary key,
    code  varchar(16)  not null,
    title varchar(120) not null
);
create unique index idx_subject_code on subjects (code);

create table school_classes (
    id               uuid primary key,
    name             varchar(64) not null,
    grade_level      varchar(32) not null,
    class_teacher_id uuid
);
create unique index idx_class_name on school_classes (name);

create table enrollments (
    id               uuid primary key,
    student_id       uuid not null,
    class_id         uuid not null,
    academic_year_id uuid not null,
    status           varchar(16) not null,
    enrolled_on      date        not null,
    constraint uq_enrollment unique (student_id, class_id, academic_year_id)
);

-- ============ Timetable ============
create table timetable_entries (
    id          uuid primary key,
    class_id    uuid       not null,
    subject_id  uuid       not null,
    teacher_id  uuid,
    day_of_week integer    not null check (day_of_week between 1 and 7),
    start_time  time       not null,
    end_time    time       not null,
    room        varchar(60),
    check (start_time < end_time)
);
create index idx_timetable_class_day on timetable_entries (class_id, day_of_week);
create index idx_timetable_teacher_day on timetable_entries (teacher_id, day_of_week);

-- ============ Attendance ============
create table attendance_records (
    id              uuid primary key,
    student_id      uuid        not null,
    attendance_date date        not null,
    status          varchar(16) not null,
    marked_at       timestamp with time zone not null,
    note            varchar(500),
    constraint uq_attendance_student_day unique (student_id, attendance_date)
);

-- ============ Gradebook ============
create table assessments (
    id              uuid primary key,
    class_id        uuid         not null,
    subject_id      uuid         not null,
    title           varchar(120) not null,
    max_score       numeric(7, 2) not null,
    assessment_date date         not null,
    term            varchar(32)
);

create table scores (
    id            uuid primary key,
    assessment_id uuid         not null,
    student_id    uuid         not null,
    score         numeric(7, 2) not null,
    constraint uq_score unique (assessment_id, student_id)
);

-- ============ Finance ============
create table invoices (
    id             uuid primary key,
    invoice_number varchar(32)   not null unique,
    student_id     uuid          not null,
    description    varchar(120)  not null,
    amount         numeric(14, 2) not null,
    amount_paid    numeric(14, 2) not null,
    currency       varchar(3)    not null,
    due_date       date          not null,
    status         varchar(16)   not null,
    issued_at      timestamp with time zone not null
);
create index idx_invoices_student on invoices (student_id);

create table payments (
    id                uuid primary key,
    student_id        uuid          not null,
    invoice_id        uuid,
    receipt_number    varchar(32)   not null,
    description       varchar(120)  not null,
    amount            numeric(14, 2) not null,
    currency          varchar(3)    not null,
    status            varchar(16)   not null,
    gateway_reference varchar(64)   unique,
    paid_at           timestamp with time zone
);
create unique index idx_payment_receipt on payments (receipt_number);
create index idx_payments_student on payments (student_id);

-- ============ Communication ============
create table announcements (
    id         uuid primary key,
    title      varchar(160)  not null,
    body       varchar(2000) not null,
    audience   varchar(16)   not null,
    status     varchar(16)   not null,
    publish_at timestamp with time zone,
    created_at timestamp with time zone not null
);

create table school_events (
    id          uuid primary key,
    title       varchar(160) not null,
    description varchar(500),
    location    varchar(120),
    starts_at   timestamp with time zone not null,
    ends_at     timestamp with time zone,
    audience    varchar(16) not null
);

-- ============ Audit (append-only; retention purge via DataPrivacyService) ============
create table audit_log (
    id          uuid primary key,
    actor       varchar(64)   not null,
    actor_role  varchar(16)   not null,
    action      varchar(32)   not null,
    entity_type varchar(64)   not null,
    entity_id   varchar(64),
    details     varchar(1000),
    created_at  timestamp with time zone not null
);
create index idx_audit_entity on audit_log (entity_type, entity_id);
create index idx_audit_created on audit_log (created_at);
