-- V9: тур становится шаблоном, даты/вместимость переезжают на уровень групп.
alter table tours add column if not exists duration_days integer;
update tours set duration_days = greatest(1,
        (finish_date at time zone coalesce(nullif(timezone, ''), 'Europe/Samara'))::date
        - (start_date at time zone coalesce(nullif(timezone, ''), 'Europe/Samara'))::date + 1)
where duration_days is null and start_date is not null and finish_date is not null;
update tours set duration_days = 7 where duration_days is null;

alter table groups add column if not exists start_date timestamp with time zone;
alter table groups add column if not exists finish_date timestamp with time zone;
alter table groups add column if not exists capacity integer;
alter table groups add column if not exists status varchar(20) default 'OPEN';
update groups set status = 'OPEN' where status is null;
update groups set capacity = 10 where capacity is null;
update groups g
set start_date = coalesce(g.start_date, t.start_date),
    finish_date = coalesce(g.finish_date, t.finish_date),
    capacity = coalesce(g.capacity, t.capacity, 10)
from tours t
where g.tours_uuid = t.uuid and (g.start_date is null or g.finish_date is null);

alter table contracts add column if not exists group_uuid varchar(36);
alter table contracts add column if not exists requested_start_date timestamp with time zone;
alter table contracts add column if not exists requested_guide_uuid varchar(36);
create index if not exists idx_contracts_group on contracts (group_uuid);

create table if not exists tour_program_items (
    uuid varchar(36) primary key,
    tours_uuid varchar(36) not null,
    day_offset integer not null default 0,
    start_time_minutes integer not null default 0,
    event_name varchar(100) not null,
    duration integer not null default 60,
    type integer not null default 0,
    sort_order integer not null default 0
);
create index if not exists idx_tour_program_tour on tour_program_items (tours_uuid);

create table if not exists group_program_items (
    uuid varchar(36) primary key,
    groups_uuid varchar(36) not null,
    event_name varchar(100) not null,
    start_date timestamp with time zone not null,
    finish_date timestamp with time zone not null,
    duration integer not null default 60,
    type integer not null default 0,
    status integer not null default 0,
    reminder_sent boolean not null default false
);
create index if not exists idx_group_program_group on group_program_items (groups_uuid);

-- Шаблон программы для уже существующих туров: переносим бортовой журнал в относительные дни/время тура.
insert into tour_program_items (uuid, tours_uuid, day_offset, start_time_minutes, event_name, duration, type, sort_order)
select md5(t.uuid || ':' || j.uuid) as uuid,
       t.uuid,
       greatest(0, least(coalesce(t.duration_days, 7) - 1,
           (((j.start_date at time zone coalesce(nullif(t.timezone, ''), 'Europe/Samara'))::date
             - (t.start_date at time zone coalesce(nullif(t.timezone, ''), 'Europe/Samara'))::date)))),
       (extract(hour from (j.start_date at time zone coalesce(nullif(t.timezone, ''), 'Europe/Samara'))) * 60
        + extract(minute from (j.start_date at time zone coalesce(nullif(t.timezone, ''), 'Europe/Samara'))))::integer,
       coalesce(e.name, 'Мероприятие'),
       coalesce(e.duration, 60),
       coalesce(e.type, 0),
       row_number() over (partition by t.uuid order by j.start_date)
from tour_journal j
join tours t on t.uuid = j.tours_uuid
left join events e on e.uuid = j.events_uuid
where t.start_date is not null
  and not exists (select 1 from tour_program_items p where p.tours_uuid = t.uuid);
