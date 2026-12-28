create table study_block (
    id         bigint generated always as identity primary key,
    user_id    bigint   not null references app_user (id),
    weekday    smallint not null, -- ISO standard: 1 is Monday, 7 is Sunday
    start_time time     not null, -- local time of the user, because a weekly block has no date
    end_time   time     not null,
    activity   text     not null,

    constraint study_block_weekday check (weekday between 1 and 7),
    constraint study_block_end_after_start check (end_time > start_time),
    constraint study_block_activity_length check (char_length(activity) between 1 and 100)
);

-- The same order as the list on the page
create index study_block_user_week on study_block (user_id, weekday, start_time);
