create table app_user (
    id            bigint generated always as identity primary key,
    email         text not null,
    password_hash text not null,
    timezone      text not null,

    constraint app_user_email_unique unique (email),
    -- Without this, "Me@x.com" and "me@x.com" would be two users
    constraint app_user_email_lower_case check (email = lower(email))
);

create table course (
    id      bigint generated always as identity primary key,
    user_id bigint not null references app_user (id),
    name    text   not null
);

create index course_user_id on course (user_id);

create table course_module (
    id          bigint generated always as identity primary key,
    course_id   bigint  not null references course (id) on delete cascade,
    title       text    not null,
    position    integer not null,
    status      text    not null default 'NOT_STARTED',
    started_at  timestamptz,
    finished_at timestamptz,

    -- Checked after each statement, so one update can move many modules.
    -- A transaction can also delay the check until commit.
    constraint course_module_position_unique unique (course_id, position) deferrable initially immediate,

    -- The dates must always match the status
    constraint course_module_status_dates check (
        case status
            when 'NOT_STARTED' then started_at is null and finished_at is null
            when 'IN_PROGRESS' then started_at is not null and finished_at is null
            when 'FINISHED' then started_at is not null and finished_at is not null and finished_at >= started_at
            else false
        end
    )
);

-- A partial index: it only contains modules in progress, so each course can appear once
create unique index course_module_one_in_progress on course_module (course_id) where status = 'IN_PROGRESS';
