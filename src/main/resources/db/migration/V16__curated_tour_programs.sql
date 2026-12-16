-- V16: тематические программы туров (вместо случайной выборки мероприятий) и пересборка программ групп.
delete from tour_program_items where tours_uuid = '00000000-0000-0000-0000-000000000101';
insert into tour_program_items (uuid, tours_uuid, day_offset, start_time_minutes, event_name, duration, type, sort_order, event_id, event_description)
select md5('tutandtam-v16-template:' || v.tour || ':' || v.day || ':' || v.ord)::uuid::text, v.tour, v.day, v.start_min, e.name, e.duration, e.type, v.ord, e.uuid, e.description
from (values ('00000000-0000-0000-0000-000000000101', 0, 540, 'Трансфер из аэропорта', 0),('00000000-0000-0000-0000-000000000101', 0, 840, 'Заселение в отель', 1),('00000000-0000-0000-0000-000000000101', 1, 540, 'Треккинг к водопаду', 2),('00000000-0000-0000-0000-000000000101', 1, 840, 'Обед в национальном ресторане', 3),('00000000-0000-0000-0000-000000000101', 2, 540, 'Восхождение на смотровую', 4),('00000000-0000-0000-0000-000000000101', 2, 840, 'Дегустация местной кухни', 5),('00000000-0000-0000-0000-000000000101', 3, 540, 'Свободное время', 6),('00000000-0000-0000-0000-000000000101', 3, 840, 'Прогулка на катере', 7),('00000000-0000-0000-0000-000000000101', 4, 540, 'Завтрак в отеле', 8),('00000000-0000-0000-0000-000000000101', 4, 840, 'Вечерний костёр', 9)) as v(tour, day, start_min, event_name, ord)
join events e on e.name = v.event_name
order by v.ord;
delete from tour_program_items where tours_uuid = '00000000-0000-0000-0000-000000000102';
insert into tour_program_items (uuid, tours_uuid, day_offset, start_time_minutes, event_name, duration, type, sort_order, event_id, event_description)
select md5('tutandtam-v16-template:' || v.tour || ':' || v.day || ':' || v.ord)::uuid::text, v.tour, v.day, v.start_min, e.name, e.duration, e.type, v.ord, e.uuid, e.description
from (values ('00000000-0000-0000-0000-000000000102', 0, 540, 'Трансфер из аэропорта', 0),('00000000-0000-0000-0000-000000000102', 0, 840, 'Заселение в отель', 1),('00000000-0000-0000-0000-000000000102', 1, 540, 'Водопад Кивач', 2),('00000000-0000-0000-0000-000000000102', 1, 840, 'Обед в национальном ресторане', 3),('00000000-0000-0000-0000-000000000102', 2, 540, 'Прогулка на катере', 4),('00000000-0000-0000-0000-000000000102', 2, 840, 'Дегустация местной кухни', 5),('00000000-0000-0000-0000-000000000102', 3, 540, 'Мастер-класс ремёсел', 6),('00000000-0000-0000-0000-000000000102', 3, 840, 'Свободное время', 7),('00000000-0000-0000-0000-000000000102', 4, 540, 'Утренняя зарядка', 8),('00000000-0000-0000-0000-000000000102', 4, 840, 'Вечер у костра', 9)) as v(tour, day, start_min, event_name, ord)
join events e on e.name = v.event_name
order by v.ord;
delete from tour_program_items where tours_uuid = '00000000-0000-0000-0000-000000000103';
insert into tour_program_items (uuid, tours_uuid, day_offset, start_time_minutes, event_name, duration, type, sort_order, event_id, event_description)
select md5('tutandtam-v16-template:' || v.tour || ':' || v.day || ':' || v.ord)::uuid::text, v.tour, v.day, v.start_min, e.name, e.duration, e.type, v.ord, e.uuid, e.description
from (values ('00000000-0000-0000-0000-000000000103', 0, 540, 'Трансфер из аэропорта', 0),('00000000-0000-0000-0000-000000000103', 0, 840, 'Заселение в отель', 1),('00000000-0000-0000-0000-000000000103', 1, 540, 'Сулакский каньон', 2),('00000000-0000-0000-0000-000000000103', 1, 840, 'Обед в национальном ресторане', 3),('00000000-0000-0000-0000-000000000103', 2, 540, 'Обзорная экскурсия', 4),('00000000-0000-0000-0000-000000000103', 2, 840, 'Чегемские водопады', 5),('00000000-0000-0000-0000-000000000103', 3, 540, 'Утренняя зарядка', 6),('00000000-0000-0000-0000-000000000103', 3, 840, 'Дегустация местной кухни', 7)) as v(tour, day, start_min, event_name, ord)
join events e on e.name = v.event_name
order by v.ord;
delete from tour_program_items where tours_uuid = '00000000-0000-0000-0000-000000000104';
insert into tour_program_items (uuid, tours_uuid, day_offset, start_time_minutes, event_name, duration, type, sort_order, event_id, event_description)
select md5('tutandtam-v16-template:' || v.tour || ':' || v.day || ':' || v.ord)::uuid::text, v.tour, v.day, v.start_min, e.name, e.duration, e.type, v.ord, e.uuid, e.description
from (values ('00000000-0000-0000-0000-000000000104', 0, 540, 'Встреча в Иркутске и трансфер на Байкал', 0),('00000000-0000-0000-0000-000000000104', 0, 840, 'Заселение в отель', 1),('00000000-0000-0000-0000-000000000104', 1, 540, 'Ледовая переправа на Ольхон', 2),('00000000-0000-0000-0000-000000000104', 1, 840, 'Ужин с байкальским омулем', 3),('00000000-0000-0000-0000-000000000104', 2, 540, 'Мыс Хобой и скалы Шаманки', 4),('00000000-0000-0000-0000-000000000104', 2, 840, 'Свободное время', 5),('00000000-0000-0000-0000-000000000104', 3, 540, 'Завтрак в отеле', 6),('00000000-0000-0000-0000-000000000104', 3, 840, 'Прогулка на катере', 7)) as v(tour, day, start_min, event_name, ord)
join events e on e.name = v.event_name
order by v.ord;
delete from tour_program_items where tours_uuid = '00000000-0000-0000-0000-000000000105';
insert into tour_program_items (uuid, tours_uuid, day_offset, start_time_minutes, event_name, duration, type, sort_order, event_id, event_description)
select md5('tutandtam-v16-template:' || v.tour || ':' || v.day || ':' || v.ord)::uuid::text, v.tour, v.day, v.start_min, e.name, e.duration, e.type, v.ord, e.uuid, e.description
from (values ('00000000-0000-0000-0000-000000000105', 0, 540, 'Прилёт в Петропавловск и переезд к вулканам', 0),('00000000-0000-0000-0000-000000000105', 0, 840, 'Заселение в отель', 1),('00000000-0000-0000-0000-000000000105', 1, 540, 'Утренняя зарядка', 2),('00000000-0000-0000-0000-000000000105', 1, 840, 'Восхождение на Авачинский вулкан', 3),('00000000-0000-0000-0000-000000000105', 2, 540, 'Свободное время', 4),('00000000-0000-0000-0000-000000000105', 2, 840, 'Морская прогулка к островам', 5),('00000000-0000-0000-0000-000000000105', 3, 540, 'Прогулка на катере', 6),('00000000-0000-0000-0000-000000000105', 3, 840, 'Ужин с крабами', 7),('00000000-0000-0000-0000-000000000105', 4, 540, 'Завтрак в отеле', 8),('00000000-0000-0000-0000-000000000105', 4, 840, 'Вечерний костёр', 9)) as v(tour, day, start_min, event_name, ord)
join events e on e.name = v.event_name
order by v.ord;
delete from tour_program_items where tours_uuid = '00000000-0000-0000-0000-000000000107';
insert into tour_program_items (uuid, tours_uuid, day_offset, start_time_minutes, event_name, duration, type, sort_order, event_id, event_description)
select md5('tutandtam-v16-template:' || v.tour || ':' || v.day || ':' || v.ord)::uuid::text, v.tour, v.day, v.start_min, e.name, e.duration, e.type, v.ord, e.uuid, e.description
from (values ('00000000-0000-0000-0000-000000000107', 0, 540, 'Приезд в Мурманск и обзорная экскурсия', 0),('00000000-0000-0000-0000-000000000107', 0, 840, 'Заселение в отель', 1),('00000000-0000-0000-0000-000000000107', 1, 540, 'Свободное время', 2),('00000000-0000-0000-0000-000000000107', 1, 840, 'Погоня за северным сиянием', 3)) as v(tour, day, start_min, event_name, ord)
join events e on e.name = v.event_name
order by v.ord;
delete from tour_program_items where tours_uuid = '00000000-0000-0000-0000-000000000109';
insert into tour_program_items (uuid, tours_uuid, day_offset, start_time_minutes, event_name, duration, type, sort_order, event_id, event_description)
select md5('tutandtam-v16-template:' || v.tour || ':' || v.day || ':' || v.ord)::uuid::text, v.tour, v.day, v.start_min, e.name, e.duration, e.type, v.ord, e.uuid, e.description
from (values ('00000000-0000-0000-0000-000000000109', 0, 540, 'Обзорная прогулка по Калининграду', 0),('00000000-0000-0000-0000-000000000109', 0, 840, 'Заселение в отель', 1),('00000000-0000-0000-0000-000000000109', 1, 540, 'Дегустация в янтарной мастерской', 2),('00000000-0000-0000-0000-000000000109', 1, 840, 'Куршская коса', 3)) as v(tour, day, start_min, event_name, ord)
join events e on e.name = v.event_name
order by v.ord;
delete from tour_program_items where tours_uuid = '00000000-0000-0000-0000-000000000110';
insert into tour_program_items (uuid, tours_uuid, day_offset, start_time_minutes, event_name, duration, type, sort_order, event_id, event_description)
select md5('tutandtam-v16-template:' || v.tour || ':' || v.day || ':' || v.ord)::uuid::text, v.tour, v.day, v.start_min, e.name, e.duration, e.type, v.ord, e.uuid, e.description
from (values ('00000000-0000-0000-0000-000000000110', 0, 540, 'Прилёт в Стамбул и заселение', 0),('00000000-0000-0000-0000-000000000110', 0, 840, 'Исторический центр Стамбула', 1),('00000000-0000-0000-0000-000000000110', 1, 540, 'Обзорная экскурсия', 2),('00000000-0000-0000-0000-000000000110', 1, 840, 'Восточный базар и ужин', 3),('00000000-0000-0000-0000-000000000110', 2, 540, 'Перелёт в Каппадокию', 4),('00000000-0000-0000-0000-000000000110', 2, 840, 'Заселение в отель', 5),('00000000-0000-0000-0000-000000000110', 3, 540, 'Свободное время', 6),('00000000-0000-0000-0000-000000000110', 3, 840, 'Полёт на воздушном шаре', 7)) as v(tour, day, start_min, event_name, ord)
join events e on e.name = v.event_name
order by v.ord;
delete from tour_program_items where tours_uuid = '00000000-0000-0000-0000-000000000113';
insert into tour_program_items (uuid, tours_uuid, day_offset, start_time_minutes, event_name, duration, type, sort_order, event_id, event_description)
select md5('tutandtam-v16-template:' || v.tour || ':' || v.day || ':' || v.ord)::uuid::text, v.tour, v.day, v.start_min, e.name, e.duration, e.type, v.ord, e.uuid, e.description
from (values ('00000000-0000-0000-0000-000000000113', 0, 540, 'Прилёт на Пхукет и заселение', 0),('00000000-0000-0000-0000-000000000113', 0, 840, 'Свободное время', 1),('00000000-0000-0000-0000-000000000113', 1, 540, 'Утренняя зарядка', 2),('00000000-0000-0000-0000-000000000113', 1, 840, 'Морская экскурсия по островам', 3),('00000000-0000-0000-0000-000000000113', 2, 540, 'Обзорная экскурсия', 4),('00000000-0000-0000-0000-000000000113', 2, 840, 'Тайский ужин и шоу', 5),('00000000-0000-0000-0000-000000000113', 3, 540, 'Завтрак в отеле', 6),('00000000-0000-0000-0000-000000000113', 3, 840, 'Морская прогулка к островам', 7)) as v(tour, day, start_min, event_name, ord)
join events e on e.name = v.event_name
order by v.ord;
delete from tour_program_items where tours_uuid = '00000000-0000-0000-0000-000000000114';
insert into tour_program_items (uuid, tours_uuid, day_offset, start_time_minutes, event_name, duration, type, sort_order, event_id, event_description)
select md5('tutandtam-v16-template:' || v.tour || ':' || v.day || ':' || v.ord)::uuid::text, v.tour, v.day, v.start_min, e.name, e.duration, e.type, v.ord, e.uuid, e.description
from (values ('00000000-0000-0000-0000-000000000114', 0, 540, 'Прилёт в Париж и прогулка по Сене', 0),('00000000-0000-0000-0000-000000000114', 0, 840, 'Заселение в отель', 1),('00000000-0000-0000-0000-000000000114', 1, 540, 'Обзорная экскурсия', 2),('00000000-0000-0000-0000-000000000114', 1, 840, 'Лувр и Елисейские поля', 3),('00000000-0000-0000-0000-000000000114', 2, 540, 'Утренняя зарядка', 4),('00000000-0000-0000-0000-000000000114', 2, 840, 'Версаль', 5),('00000000-0000-0000-0000-000000000114', 3, 540, 'Завтрак в отеле', 6),('00000000-0000-0000-0000-000000000114', 3, 840, 'Ужин в Латинском квартале', 7)) as v(tour, day, start_min, event_name, ord)
join events e on e.name = v.event_name
order by v.ord;

-- Пересобираем программы групп из обновлённых шаблонов.
do $$
declare
  grp record; item record; tz text; local_date date; local_time time; start_ts timestamptz;
begin
  for grp in
    select g.uuid, g.start_date_start, t.timezone, g.tours_uuid
    from (
      select g.uuid, g.tours_uuid, g.start_date as start_date_start
      from groups g
      where g.tours_uuid = any(array['00000000-0000-0000-0000-000000000101','00000000-0000-0000-0000-000000000102','00000000-0000-0000-0000-000000000103','00000000-0000-0000-0000-000000000104','00000000-0000-0000-0000-000000000105','00000000-0000-0000-0000-000000000107','00000000-0000-0000-0000-000000000109','00000000-0000-0000-0000-000000000110','00000000-0000-0000-0000-000000000113','00000000-0000-0000-0000-000000000114'])
    ) g
    join tours t on t.uuid = g.tours_uuid
  loop
    tz := coalesce(nullif(grp.timezone, ''), 'Europe/Samara');
    delete from group_program_items where groups_uuid = grp.uuid;
    for item in
      select p.* from tour_program_items p where p.tours_uuid = grp.tours_uuid
      order by p.day_offset, p.start_time_minutes, p.sort_order
    loop
      local_date := (grp.start_date_start at time zone tz)::date + item.day_offset;
      local_time := make_time(item.start_time_minutes / 60, item.start_time_minutes % 60, 0);
      start_ts := (local_date + local_time) at time zone tz;
      insert into group_program_items (uuid, groups_uuid, event_name, start_date, finish_date, duration, type, status, reminder_sent, day_offset, event_id, event_description, manual_status)
      values (md5('tutandtam-v16-gpi:' || grp.uuid || ':' || item.uuid)::uuid::text, grp.uuid, item.event_name,
              start_ts, start_ts + (item.duration || ' minutes')::interval, item.duration, item.type, 0, false,
              item.day_offset, item.event_id, item.event_description, false);
    end loop;
  end loop;
end $$;
