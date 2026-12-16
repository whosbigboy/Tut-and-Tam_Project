-- V13: мероприятие-шаблон без даты, снимок программы и ручной/автоматический статус группы.
alter table events add column if not exists description varchar(500);
update events set description = 'Краткое описание мероприятия «' || name || '».'
where description is null or btrim(description) = '';

alter table tours add column if not exists created_at timestamp with time zone;
update tours set created_at = coalesce(created_at, start_date, now()) where created_at is null;

alter table tour_program_items add column if not exists event_id varchar(36);
alter table tour_program_items add column if not exists event_description varchar(500);
update tour_program_items p
set event_id = e.uuid,
    event_description = coalesce(nullif(e.description, ''), p.event_name)
from events e
where p.event_id is null and lower(e.name) = lower(p.event_name);

alter table group_program_items add column if not exists day_offset integer;
alter table group_program_items add column if not exists event_id varchar(36);
alter table group_program_items add column if not exists event_description varchar(500);
alter table group_program_items add column if not exists manual_status boolean not null default false;
update group_program_items set day_offset = 0 where day_offset is null;
alter table group_program_items alter column day_offset set default 0;

update group_program_items g
set event_id = e.uuid,
    event_description = coalesce(nullif(e.description, ''), g.event_name)
from events e
where g.event_id is null and lower(e.name) = lower(g.event_name);

create index if not exists idx_tour_program_event on tour_program_items (event_id);
create index if not exists idx_group_program_event on group_program_items (event_id);
create index if not exists idx_tour_program_day on tour_program_items (tours_uuid, day_offset, start_time_minutes);
create index if not exists idx_group_program_start on group_program_items (start_date);
