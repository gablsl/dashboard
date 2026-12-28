-- Optional links. Deleting a course keeps the weekly blocks and the study history.
alter table study_block
    add column course_id bigint references course (id) on delete set null;

alter table study_session
    add column module_id bigint references course_module (id) on delete set null;

-- PostgreSQL does not create these for foreign keys, and deleting a course needs them
create index study_block_course on study_block (course_id);
create index study_session_module on study_session (module_id);
