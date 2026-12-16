-- V10: демонстрационные гиды, туристы и по три почти заполненные группы для каждого тура.
-- Миграция идемпотентна и не изменяет существующих пользователей, туристов и договоры:
-- все записи создаются с детерминированными UUID и только если их ещё нет.

-- 1. Демо-гид из README (пароль guide123) + по одному гиду на каждый тур.
insert into guides (uuid, fio, password_hash, phone_num, email, social_id)
values (
    '00000000-0000-0000-0000-000000000011',
    'Игорь Ветров',
    '$2a$10$2ZKXdgQpkGGe62ciky4u3OAntdfPUusd/XFnV6z.MJoY6ZjMa.CSK',
    '90000000002',
    'guide@tutandtam.ru',
    null
)
on conflict (uuid) do nothing;

with tour_rows as (
    select uuid, row_number() over (order by uuid) as rn
    from tours
),
names(rn, fio) as (
    values
        (1, 'Алексей Смирнов'),
        (2, 'Мария Ковалёва'),
        (3, 'Дмитрий Орлов'),
        (4, 'Елена Соколова'),
        (5, 'Иван Лебедев'),
        (6, 'Ольга Морозова'),
        (7, 'Сергей Волков'),
        (8, 'Анна Зайцева'),
        (9, 'Павел Никитин'),
        (10, 'Наталья Павлова'),
        (11, 'Артём Романов'),
        (12, 'Виктория Белова'),
        (13, 'Максим Фёдоров'),
        (14, 'Юлия Михайлова'),
        (15, 'Роман Тихонов')
)
insert into guides (uuid, fio, password_hash, phone_num, email, social_id)
select
    md5('tutandtam-v10-guide:' || tr.uuid)::uuid::text,
    coalesce(n.fio, 'Гид ' || tr.rn),
    '$2a$10$2ZKXdgQpkGGe62ciky4u3OAntdfPUusd/XFnV6z.MJoY6ZjMa.CSK',
    '9' || lpad((100000000 + tr.rn)::text, 10, '0'),
    'tour.guide' || tr.rn || '@tutandtam.ru',
    null
from tour_rows tr
left join names n on n.rn = ((tr.rn - 1) % 15) + 1
where not exists (select 1 from guides g where g.uuid = md5('tutandtam-v10-guide:' || tr.uuid)::uuid::text)
  and not exists (select 1 from guides g where g.email = 'tour.guide' || tr.rn || '@tutandtam.ru')
on conflict (uuid) do nothing;

-- 2. Демо-туристы (30 человек). Username-ы не пересекаются с аккаунтами пользователя и не меняют существующих.
with numbers as (
    select generate_series(1, 30) as n
),
names(n, fio) as (
    values
        (1, 'Александр Иванов'), (2, 'Екатерина Петрова'), (3, 'Михаил Сидоров'),
        (4, 'Анастасия Кузнецова'), (5, 'Денис Смирнов'), (6, 'Ирина Волкова'),
        (7, 'Андрей Соколов'), (8, 'Татьяна Морозова'), (9, 'Кирилл Лебедев'),
        (10, 'Светлана Новикова'), (11, 'Егор Орлов'), (12, 'Марина Фёдорова'),
        (13, 'Никита Зайцев'), (14, 'Полина Павлова'), (15, 'Владимир Михайлов'),
        (16, 'Дарья Белова'), (17, 'Станислав Романов'), (18, 'Ксения Никитина'),
        (19, 'Григорий Тихонов'), (20, 'Алина Комарова'), (21, 'Тимур Васильев'),
        (22, 'Вера Гусева'), (23, 'Олег Дмитриев'), (24, 'Софья Киселёва'),
        (25, 'Арсений Макаров'), (26, 'Елизавета Андреева'), (27, 'Виктор Ковалёв'),
        (28, 'Людмила Тарасова'), (29, 'Глеб Родионов'), (30, 'Ева Виноградова')
)
insert into tourists (uuid, fio, birthdate, phone_num, email, created_at, medical_type, tg_username, tg_id)
select
    md5('tutandtam-v10-tourist:' || num.n)::uuid::text,
    nm.fio,
    (timestamp '1985-01-15 00:00:00' + ((num.n * 197) || ' days')::interval) at time zone 'UTC',
    '79' || lpad((100000000 + num.n)::text, 9, '0'),
    'demo.tourist' || lpad(num.n::text, 2, '0') || '@example.com',
    now(),
    num.n % 4,
    '@tutandtam_demo_' || lpad(num.n::text, 2, '0'),
    null
from numbers num
join names nm on nm.n = num.n
where not exists (select 1 from tourists t where t.uuid = md5('tutandtam-v10-tourist:' || num.n)::uuid::text)
  and not exists (
      select 1 from tourists t
      where lower(replace(coalesce(t.tg_username, ''), '@', '')) = 'tutandtam_demo_' || lpad(num.n::text, 2, '0')
  )
  and not exists (
      select 1 from tourists t where t.email = 'demo.tourist' || lpad(num.n::text, 2, '0') || '@example.com'
  )
on conflict (uuid) do nothing;

-- 3. По три открытые группы на каждый тур (вместимость 10, свободно 1–2 места).
-- Группы одного тура идут последовательно: следующая стартует на следующий день после окончания предыдущей.
-- Дата окончания строго start + duration_days - 1.
with tour_rows as (
    select uuid, name, coalesce(nullif(timezone, ''), 'Europe/Samara') as tz,
           coalesce(duration_days, 7) as d
    from tours
),
manager_row as (
    select uuid from manager order by uuid limit 1
),
seeded as (
    select
        tr.uuid as tour_uuid,
        tr.name as tour_name,
        tr.tz,
        tr.d,
        k,
        md5('tutandtam-v10-guide:' || tr.uuid)::uuid::text as guide_uuid,
        (
            (timestamp '2026-12-25 14:00:00' + (((k - 1) * tr.d) || ' days')::interval)
            at time zone tr.tz
        ) as start_ts
    from tour_rows tr
    cross join generate_series(1, 3) as k
)
insert into groups (uuid, name, creation_datetime, manager_uuid, guides_uuid, tours_uuid,
                    start_date, finish_date, capacity, status)
select
    md5('tutandtam-v10-group:' || s.tour_uuid || ':' || s.k)::uuid::text,
    s.tour_name || ' · группа ' || s.k,
    now(),
    (select uuid from manager_row),
    s.guide_uuid,
    s.tour_uuid,
    s.start_ts,
    s.start_ts + ((s.d - 1) || ' days')::interval,
    10,
    'OPEN'
from seeded s
where not exists (
    select 1 from groups g where g.uuid = md5('tutandtam-v10-group:' || s.tour_uuid || ':' || s.k)::uuid::text
)
on conflict (uuid) do nothing;

-- 4. Почти полностью заполненный состав групп: 8 или 9 мест из 10.
with seeded_groups as (
    select
        g.uuid as group_uuid,
        row_number() over (order by g.tours_uuid, g.start_date, g.uuid) as grn,
        case when row_number() over (order by g.tours_uuid, g.start_date, g.uuid) % 3 = 0 then 9 else 8 end as seats
    from groups g
    where g.uuid like '________-____-____-____-____________'
      and exists (
          select 1 from tours t
          where t.uuid = g.tours_uuid
            and (
                md5('tutandtam-v10-group:' || t.uuid || ':1')::uuid::text = g.uuid
                or md5('tutandtam-v10-group:' || t.uuid || ':2')::uuid::text = g.uuid
                or md5('tutandtam-v10-group:' || t.uuid || ':3')::uuid::text = g.uuid
            )
      )
),
tourist_list as (
    select md5('tutandtam-v10-tourist:' || n)::uuid::text as tourist_uuid, n,
           row_number() over (order by n) as trn
    from generate_series(1, 30) as n
    where exists (select 1 from tourists t where t.uuid = md5('tutandtam-v10-tourist:' || n)::uuid::text)
)
insert into tourists_groups (uuid, tourists_uuid, groups_uuid, number_of_participants)
select
    md5('tutandtam-v10-member:' || sg.group_uuid || ':' || tl.tourist_uuid)::uuid::text,
    tl.tourist_uuid,
    sg.group_uuid,
    1
from seeded_groups sg
cross join generate_series(1, 9) as seat
join tourist_list tl on tl.trn = (((sg.grn - 1) * 8 + seat - 1) % 30) + 1
where seat <= sg.seats
  and not exists (
      select 1 from tourists_groups tg
      where tg.uuid = md5('tutandtam-v10-member:' || sg.group_uuid || ':' || tl.tourist_uuid)::uuid::text
  )
on conflict (uuid) do nothing;

-- 5. Программа для каждой созданной группы: снимок шаблона тура на даты группы.
insert into group_program_items (uuid, groups_uuid, event_name, start_date, finish_date,
                                 duration, type, status, reminder_sent)
select
    md5('tutandtam-v10-group-program:' || g.uuid || ':' || p.uuid)::uuid::text,
    g.uuid,
    p.event_name,
    (
        (g.start_date at time zone tz)::date
        + (p.day_offset || ' days')::interval
        + (p.start_time_minutes || ' minutes')::interval
    ) at time zone tz,
    (
        (g.start_date at time zone tz)::date
        + (p.day_offset || ' days')::interval
        + (p.start_time_minutes || ' minutes')::interval
        + (p.duration || ' minutes')::interval
    ) at time zone tz,
    p.duration,
    p.type,
    0,
    false
from groups g
join tours t on t.uuid = g.tours_uuid
cross join lateral (select coalesce(nullif(t.timezone, ''), 'Europe/Samara') as tz) z
join tour_program_items p on p.tours_uuid = t.uuid
where (
        md5('tutandtam-v10-group:' || t.uuid || ':1')::uuid::text = g.uuid
        or md5('tutandtam-v10-group:' || t.uuid || ':2')::uuid::text = g.uuid
        or md5('tutandtam-v10-group:' || t.uuid || ':3')::uuid::text = g.uuid
)
and not exists (
    select 1 from group_program_items gp
    where gp.uuid = md5('tutandtam-v10-group-program:' || g.uuid || ':' || p.uuid)::uuid::text
)
on conflict (uuid) do nothing;
