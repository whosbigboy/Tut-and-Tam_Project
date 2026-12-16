-- Мероприятие (events) — шаблон, а конкретное вхождение хранится в tour_journal.
-- Плановое время вхождения — start_date; для старых записей, где оно не заполнено,
-- переносим datetime шаблона. Одно и то же мероприятие можно добавлять в тур многократно,
-- если отличается время вхождения.
update tour_journal j
set start_date = e.datetime
from events e
where j.events_uuid = e.uuid
  and j.start_date is null
  and e.datetime is not null;

alter table events alter column datetime drop not null;

create index if not exists idx_journal_event
    on tour_journal (events_uuid, tours_uuid);

-- Одинаковое мероприятие в одном туре допускается только в разное время.
create unique index if not exists uq_journal_tour_event_start
    on tour_journal (tours_uuid, events_uuid, start_date);
