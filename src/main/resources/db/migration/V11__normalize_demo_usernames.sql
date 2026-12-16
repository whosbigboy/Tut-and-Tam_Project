-- V11: у демо-туристов V10 username сохраняем в каноническом виде без ведущего @.
-- Затрагивает только детерминированные UUID из V10, существующие аккаунты не изменяются.
update tourists
set tg_username = ltrim(tg_username, '@')
where tg_username like '@%'
  and (uuid in (
      select md5('tutandtam-v10-tourist:' || n)::uuid::text
      from generate_series(1, 30) as n
  ));
