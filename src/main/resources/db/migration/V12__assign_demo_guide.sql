-- V12: демо-гид из README (guide@tutandtam.ru) закреплён за группами тура «Карелия»,
-- чтобы у демонстрационного гида была активная группа для сценариев бота.
update groups g
set guides_uuid = '00000000-0000-0000-0000-000000000011'
where g.tours_uuid = '00000000-0000-0000-0000-000000000102'
  and g.uuid in (
      select md5('tutandtam-v10-group:' || t.uuid || ':' || k)::uuid::text
      from tours t
      cross join generate_series(1, 3) as k
      where t.uuid = '00000000-0000-0000-0000-000000000102'
  );
