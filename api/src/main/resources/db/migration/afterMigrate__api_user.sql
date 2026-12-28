-- Flyway runs this file after the migrations, on every start.
-- So a new password in .env is applied, and new tables get the permissions too.
do $$
begin
    if not exists (select from pg_roles where rolname = 'athena_api') then
        create role athena_api;
    end if;
end
$$;

alter role athena_api with login nosuperuser nocreatedb nocreaterole noreplication nobypassrls password '${api_password}';

-- Read and write data, but not create, change, empty or drop tables
revoke create on schema public from public;
grant usage on schema public to athena_api;
grant select, insert, update, delete on all tables in schema public to athena_api;

-- The migration history belongs to Flyway
revoke all on flyway_schema_history from athena_api;
