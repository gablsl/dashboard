create table study_session (
    id           bigint generated always as identity primary key,
    user_id      bigint      not null references app_user (id),
    -- Deleting a block must not delete the study history, so the session stays without a block
    block_id     bigint      references study_block (id) on delete set null,
    study_date   date        not null, -- local date of the user, not UTC
    minutes      integer     not null,
    completed_at timestamptz not null,

    constraint study_session_minutes check (minutes > 0),
    -- One block cannot be completed twice in one day
    constraint study_session_once_a_day unique (block_id, study_date)
);

-- For the streak, which reads the dates of one user
create index study_session_user_date on study_session (user_id, study_date);
