alter table music_band add column if not exists version bigint not null default 0;
create table if not exists import_history (
    id bigint generated always as identity primary key,
    username text not null,
    status text not null,
    added integer
);
