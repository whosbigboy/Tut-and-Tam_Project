-- V7: каталог из 15 туров (3 старых обновлены + 12 новых), мероприятия и часовые пояса туров.
alter table tours add column if not exists country varchar(100);
alter table tours add column if not exists timezone varchar(64);
alter table tours add column if not exists image_url varchar(500);

-- старые туры: новые даты, страна, пояс и фото
insert into tours (uuid, name, description, is_active, direction, country, timezone, image_url, price, start_date, finish_date, capacity)
values ('00000000-0000-0000-0000-000000000101', 'Алтай: тропа к Белухе', 'Двенадцать дней в горах Алтая: перевалы, кедровые леса и ночёвки у костра.', true, 'Горный Алтай', 'Россия', 'Asia/Barnaul', 'https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?auto=format&fit=crop&w=1200&q=70', 78000.00, '2026-12-16T10:00:00Z', '2026-12-27T10:00:00Z', 10)
on conflict (uuid) do update set name=excluded.name, description=excluded.description, is_active=excluded.is_active, direction=excluded.direction, country=excluded.country, timezone=excluded.timezone, image_url=excluded.image_url, price=excluded.price, start_date=excluded.start_date, finish_date=excluded.finish_date, capacity=excluded.capacity;
insert into tours (uuid, name, description, is_active, direction, country, timezone, image_url, price, start_date, finish_date, capacity)
values ('00000000-0000-0000-0000-000000000102', 'Карелия: шхеры и водопады', 'Ладожские шхеры, водопад Кивач и рускеальские мраморы.', true, 'Карелия', 'Россия', 'Europe/Moscow', 'https://images.unsplash.com/photo-1470770841072-f978cf4d019e?auto=format&fit=crop&w=1200&q=70', 54000.00, '2026-12-16T10:00:00Z', '2026-12-21T10:00:00Z', 10)
on conflict (uuid) do update set name=excluded.name, description=excluded.description, is_active=excluded.is_active, direction=excluded.direction, country=excluded.country, timezone=excluded.timezone, image_url=excluded.image_url, price=excluded.price, start_date=excluded.start_date, finish_date=excluded.finish_date, capacity=excluded.capacity;
insert into tours (uuid, name, description, is_active, direction, country, timezone, image_url, price, start_date, finish_date, capacity)
values ('00000000-0000-0000-0000-000000000103', 'Дагестан: дорога орлов', 'Сулакский каньон, древний Дербент и солёное озеро Баскунчак.', true, 'Дагестан', 'Россия', 'Europe/Moscow', 'https://images.unsplash.com/photo-1500534314209-a25ddb2bd429?auto=format&fit=crop&w=1200&q=70', 62000.00, '2026-12-16T10:00:00Z', '2026-12-22T10:00:00Z', 10)
on conflict (uuid) do update set name=excluded.name, description=excluded.description, is_active=excluded.is_active, direction=excluded.direction, country=excluded.country, timezone=excluded.timezone, image_url=excluded.image_url, price=excluded.price, start_date=excluded.start_date, finish_date=excluded.finish_date, capacity=excluded.capacity;

-- 12 новых туров
insert into tours (uuid, name, description, is_active, direction, country, timezone, image_url, price, start_date, finish_date, capacity)
values ('00000000-0000-0000-0000-000000000104', 'Байкал: лёд и Ольхон', 'Шесть дней на зимнем Байкале: лёд Ольхона, мыс Хобой и байкальский омуль.', true, 'Байкал', 'Россия', 'Asia/Irkutsk', 'https://images.unsplash.com/photo-1509316785289-025f5b846b35?auto=format&fit=crop&w=1200&q=70', 69000.00, '2026-12-16T10:00:00Z', '2026-12-21T10:00:00Z', 10)
on conflict (uuid) do update set name=excluded.name, description=excluded.description, is_active=excluded.is_active, direction=excluded.direction, country=excluded.country, timezone=excluded.timezone, image_url=excluded.image_url, price=excluded.price, start_date=excluded.start_date, finish_date=excluded.finish_date, capacity=excluded.capacity;
insert into tours (uuid, name, description, is_active, direction, country, timezone, image_url, price, start_date, finish_date, capacity)
values ('00000000-0000-0000-0000-000000000105', 'Камчатка: вулканы и океан', 'Восхождение на Авачинский вулкан, горячие источники и морская прогулка к островам.', true, 'Камчатка', 'Россия', 'Asia/Kamchatka', 'https://images.unsplash.com/photo-1510414842594-a61c69b5ae57?auto=format&fit=crop&w=1200&q=70', 129000.00, '2026-12-16T10:00:00Z', '2026-12-23T10:00:00Z', 10)
on conflict (uuid) do update set name=excluded.name, description=excluded.description, is_active=excluded.is_active, direction=excluded.direction, country=excluded.country, timezone=excluded.timezone, image_url=excluded.image_url, price=excluded.price, start_date=excluded.start_date, finish_date=excluded.finish_date, capacity=excluded.capacity;
insert into tours (uuid, name, description, is_active, direction, country, timezone, image_url, price, start_date, finish_date, capacity)
values ('00000000-0000-0000-0000-000000000106', 'Сочи: море и горы', 'Красная Поляна, канатные дороги и вечерние прогулки по набережной Сочи.', true, 'Сочи', 'Россия', 'Europe/Moscow', 'https://images.unsplash.com/photo-1531366936337-7c912a4589a7?auto=format&fit=crop&w=1200&q=70', 56000.00, '2026-12-16T10:00:00Z', '2026-12-20T10:00:00Z', 10)
on conflict (uuid) do update set name=excluded.name, description=excluded.description, is_active=excluded.is_active, direction=excluded.direction, country=excluded.country, timezone=excluded.timezone, image_url=excluded.image_url, price=excluded.price, start_date=excluded.start_date, finish_date=excluded.finish_date, capacity=excluded.capacity;
insert into tours (uuid, name, description, is_active, direction, country, timezone, image_url, price, start_date, finish_date, capacity)
values ('00000000-0000-0000-0000-000000000107', 'Мурманск: северное сияние', 'Охота за северным сиянием, Териберка и ужин с камчатскими крабами.', true, 'Мурманская область', 'Россия', 'Europe/Moscow', 'https://images.unsplash.com/photo-1518548419970-58e3b4079ab2?auto=format&fit=crop&w=1200&q=70', 74000.00, '2026-12-16T10:00:00Z', '2026-12-20T10:00:00Z', 10)
on conflict (uuid) do update set name=excluded.name, description=excluded.description, is_active=excluded.is_active, direction=excluded.direction, country=excluded.country, timezone=excluded.timezone, image_url=excluded.image_url, price=excluded.price, start_date=excluded.start_date, finish_date=excluded.finish_date, capacity=excluded.capacity;
insert into tours (uuid, name, description, is_active, direction, country, timezone, image_url, price, start_date, finish_date, capacity)
values ('00000000-0000-0000-0000-000000000108', 'Кавказ: Приэльбрусье', 'Канатная дорога на Эльбрус, Чегемские водопады и вечера у костра в горах.', true, 'Кавказ', 'Россия', 'Europe/Moscow', 'https://images.unsplash.com/photo-1565008576549-57569a49371d?auto=format&fit=crop&w=1200&q=70', 61000.00, '2026-12-16T10:00:00Z', '2026-12-21T10:00:00Z', 10)
on conflict (uuid) do update set name=excluded.name, description=excluded.description, is_active=excluded.is_active, direction=excluded.direction, country=excluded.country, timezone=excluded.timezone, image_url=excluded.image_url, price=excluded.price, start_date=excluded.start_date, finish_date=excluded.finish_date, capacity=excluded.capacity;
insert into tours (uuid, name, description, is_active, direction, country, timezone, image_url, price, start_date, finish_date, capacity)
values ('00000000-0000-0000-0000-000000000109', 'Калининград: янтарь и Балтика', 'Куршская коса, Светлогорск и янтарные мастерские на берегу Балтики.', true, 'Калининград', 'Россия', 'Europe/Kaliningrad', 'https://images.unsplash.com/photo-1583422409516-2895a77efded?auto=format&fit=crop&w=1200&q=70', 48000.00, '2026-12-16T10:00:00Z', '2026-12-20T10:00:00Z', 10)
on conflict (uuid) do update set name=excluded.name, description=excluded.description, is_active=excluded.is_active, direction=excluded.direction, country=excluded.country, timezone=excluded.timezone, image_url=excluded.image_url, price=excluded.price, start_date=excluded.start_date, finish_date=excluded.finish_date, capacity=excluded.capacity;
insert into tours (uuid, name, description, is_active, direction, country, timezone, image_url, price, start_date, finish_date, capacity)
values ('00000000-0000-0000-0000-000000000110', 'Турция: Стамбул и Каппадокия', 'Исторический Стамбул, перелёт в Каппадокию и полёт на воздушном шаре на рассвете.', true, 'Турция', 'Турция', 'Europe/Istanbul', 'https://images.unsplash.com/photo-1524231757912-21f4fe3a7200?auto=format&fit=crop&w=1200&q=70', 89000.00, '2026-12-16T10:00:00Z', '2026-12-22T10:00:00Z', 10)
on conflict (uuid) do update set name=excluded.name, description=excluded.description, is_active=excluded.is_active, direction=excluded.direction, country=excluded.country, timezone=excluded.timezone, image_url=excluded.image_url, price=excluded.price, start_date=excluded.start_date, finish_date=excluded.finish_date, capacity=excluded.capacity;
insert into tours (uuid, name, description, is_active, direction, country, timezone, image_url, price, start_date, finish_date, capacity)
values ('00000000-0000-0000-0000-000000000111', 'Египет: Хургада и пирамиды', 'Пирамиды Гизы, снорклинг в Красном море и восточный базар Хургады.', true, 'Египет', 'Египет', 'Africa/Cairo', 'https://images.unsplash.com/photo-1503177119275-0aa32b3a9368?auto=format&fit=crop&w=1200&q=70', 95000.00, '2026-12-16T10:00:00Z', '2026-12-22T10:00:00Z', 10)
on conflict (uuid) do update set name=excluded.name, description=excluded.description, is_active=excluded.is_active, direction=excluded.direction, country=excluded.country, timezone=excluded.timezone, image_url=excluded.image_url, price=excluded.price, start_date=excluded.start_date, finish_date=excluded.finish_date, capacity=excluded.capacity;
insert into tours (uuid, name, description, is_active, direction, country, timezone, image_url, price, start_date, finish_date, capacity)
values ('00000000-0000-0000-0000-000000000112', 'ОАЭ: Дубай и пустыня', 'Бурдж-Халифа, сафари по дюнам и вечерний круиз вдоль Дубай Марины.', true, 'ОАЭ', 'ОАЭ', 'Asia/Dubai', 'https://images.unsplash.com/photo-1512453979798-5ea266f8880c?auto=format&fit=crop&w=1200&q=70', 112000.00, '2026-12-16T10:00:00Z', '2026-12-20T10:00:00Z', 10)
on conflict (uuid) do update set name=excluded.name, description=excluded.description, is_active=excluded.is_active, direction=excluded.direction, country=excluded.country, timezone=excluded.timezone, image_url=excluded.image_url, price=excluded.price, start_date=excluded.start_date, finish_date=excluded.finish_date, capacity=excluded.capacity;
insert into tours (uuid, name, description, is_active, direction, country, timezone, image_url, price, start_date, finish_date, capacity)
values ('00000000-0000-0000-0000-000000000113', 'Таиланд: Пхукет и острова', 'Острова Андаманского моря, буддийские храмы и тайская кухня Пхукета.', true, 'Таиланд', 'Таиланд', 'Asia/Bangkok', 'https://images.unsplash.com/photo-1528181304800-259b08848526?auto=format&fit=crop&w=1200&q=70', 118000.00, '2026-12-16T10:00:00Z', '2026-12-23T10:00:00Z', 10)
on conflict (uuid) do update set name=excluded.name, description=excluded.description, is_active=excluded.is_active, direction=excluded.direction, country=excluded.country, timezone=excluded.timezone, image_url=excluded.image_url, price=excluded.price, start_date=excluded.start_date, finish_date=excluded.finish_date, capacity=excluded.capacity;
insert into tours (uuid, name, description, is_active, direction, country, timezone, image_url, price, start_date, finish_date, capacity)
values ('00000000-0000-0000-0000-000000000114', 'Франция: Париж и Версаль', 'Лувр, Версаль, прогулки по Сене и ужины в Латинском квартале.', true, 'Франция', 'Франция', 'Europe/Paris', 'https://images.unsplash.com/photo-1502602898657-3e91760cbb34?auto=format&fit=crop&w=1200&q=70', 139000.00, '2026-12-16T10:00:00Z', '2026-12-22T10:00:00Z', 10)
on conflict (uuid) do update set name=excluded.name, description=excluded.description, is_active=excluded.is_active, direction=excluded.direction, country=excluded.country, timezone=excluded.timezone, image_url=excluded.image_url, price=excluded.price, start_date=excluded.start_date, finish_date=excluded.finish_date, capacity=excluded.capacity;
insert into tours (uuid, name, description, is_active, direction, country, timezone, image_url, price, start_date, finish_date, capacity)
values ('00000000-0000-0000-0000-000000000115', 'Италия: Рим, Флоренция, Венеция', 'Колизей, галереи Флоренции и гондолы Венеции — три города за одну поездку.', true, 'Италия', 'Италия', 'Europe/Rome', 'https://images.unsplash.com/photo-1552832230-c0197dd311b5?auto=format&fit=crop&w=1200&q=70', 149000.00, '2026-12-16T10:00:00Z', '2026-12-23T10:00:00Z', 10)
on conflict (uuid) do update set name=excluded.name, description=excluded.description, is_active=excluded.is_active, direction=excluded.direction, country=excluded.country, timezone=excluded.timezone, image_url=excluded.image_url, price=excluded.price, start_date=excluded.start_date, finish_date=excluded.finish_date, capacity=excluded.capacity;

-- старые мероприятия (время под новые даты старых туров)
insert into events (uuid, name, datetime, duration, type) values ('00000000-0000-0000-0000-000000000201', 'Трансфер из аэропорта', '2026-12-16T08:00:00Z', 90, 0)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into events (uuid, name, datetime, duration, type) values ('00000000-0000-0000-0000-000000000202', 'Завтрак в лагере', '2026-12-17T01:00:00Z', 60, 2)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into events (uuid, name, datetime, duration, type) values ('00000000-0000-0000-0000-000000000203', 'Треккинг к водопаду', '2026-12-17T03:30:00Z', 240, 4)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into events (uuid, name, datetime, duration, type) values ('00000000-0000-0000-0000-000000000204', 'Ужин у костра', '2026-12-19T12:00:00Z', 120, 2)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into events (uuid, name, datetime, duration, type) values ('00000000-0000-0000-0000-000000000205', 'Восхождение на смотровую', '2026-12-20T00:30:00Z', 300, 4)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into events (uuid, name, datetime, duration, type) values ('00000000-0000-0000-0000-000000000206', 'Баня и отдых', '2026-12-21T10:00:00Z', 150, 3)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into events (uuid, name, datetime, duration, type) values ('00000000-0000-0000-0000-000000000207', 'Водопад Кивач', '2026-12-18T08:00:00Z', 180, 1)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into events (uuid, name, datetime, duration, type) values ('00000000-0000-0000-0000-000000000208', 'Сулакский каньон', '2026-12-18T06:30:00Z', 300, 1)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into events (uuid, name, datetime, duration, type) values ('00000000-0000-0000-0000-000000000209', 'Сбор группы у трансфера', '2026-12-16T07:30:00Z', 45, 0)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('00000000-0000-0000-0000-000000000601', '00000000-0000-0000-0000-000000000101', '00000000-0000-0000-0000-000000000201', 0, '2026-12-16T08:00:00Z', '2026-12-16T09:30:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('00000000-0000-0000-0000-000000000602', '00000000-0000-0000-0000-000000000101', '00000000-0000-0000-0000-000000000202', 0, '2026-12-17T01:00:00Z', '2026-12-17T02:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('00000000-0000-0000-0000-000000000603', '00000000-0000-0000-0000-000000000101', '00000000-0000-0000-0000-000000000203', 0, '2026-12-17T03:30:00Z', '2026-12-17T07:30:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('00000000-0000-0000-0000-000000000604', '00000000-0000-0000-0000-000000000101', '00000000-0000-0000-0000-000000000204', 0, '2026-12-19T12:00:00Z', '2026-12-19T14:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('00000000-0000-0000-0000-000000000605', '00000000-0000-0000-0000-000000000101', '00000000-0000-0000-0000-000000000205', 0, '2026-12-20T00:30:00Z', '2026-12-20T05:30:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('00000000-0000-0000-0000-000000000606', '00000000-0000-0000-0000-000000000101', '00000000-0000-0000-0000-000000000206', 0, '2026-12-21T10:00:00Z', '2026-12-21T12:30:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('00000000-0000-0000-0000-000000000610', '00000000-0000-0000-0000-000000000101', '00000000-0000-0000-0000-000000000202', 0, '2026-12-24T01:00:00Z', '2026-12-24T02:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('00000000-0000-0000-0000-000000000607', '00000000-0000-0000-0000-000000000102', '00000000-0000-0000-0000-000000000207', 0, '2026-12-18T08:00:00Z', '2026-12-18T11:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('00000000-0000-0000-0000-000000000608', '00000000-0000-0000-0000-000000000103', '00000000-0000-0000-0000-000000000208', 0, '2026-12-18T06:30:00Z', '2026-12-18T11:30:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('00000000-0000-0000-0000-000000000609', '00000000-0000-0000-0000-000000000101', '00000000-0000-0000-0000-000000000209', 0, '2026-12-16T07:30:00Z', '2026-12-16T08:15:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;

-- мероприятия и программа новых туров
insert into events (uuid, name, datetime, duration, type) values ('ece7e773-38cb-58bc-80df-01981c65fcb6', 'Встреча в Иркутске и трансфер на Байкал', '2026-12-16T07:00:00Z', 180, 0)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('4ecfb1bd-0187-5905-a864-4e196a148b1b', '00000000-0000-0000-0000-000000000104', 'ece7e773-38cb-58bc-80df-01981c65fcb6', 0, '2026-12-16T07:00:00Z', '2026-12-16T10:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('1ba5462f-4f0d-579d-b91c-87e9ec8c4aec', 'Ледовая переправа на Ольхон', '2026-12-17T02:00:00Z', 240, 1)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('797c6049-1ad8-5392-ace4-7ee0a6711f00', '00000000-0000-0000-0000-000000000104', '1ba5462f-4f0d-579d-b91c-87e9ec8c4aec', 0, '2026-12-17T02:00:00Z', '2026-12-17T06:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('f8716ba3-4236-57a0-9d54-e3ce70e1165f', 'Ужин с байкальским омулем', '2026-12-17T11:00:00Z', 120, 2)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('e9a1ea4c-e101-5059-8a6a-47c7d8c01bed', '00000000-0000-0000-0000-000000000104', 'f8716ba3-4236-57a0-9d54-e3ce70e1165f', 0, '2026-12-17T11:00:00Z', '2026-12-17T13:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('298763b8-6641-5cfb-94a9-47d5ce5f5ec8', 'Мыс Хобой и скалы Шаманки', '2026-12-18T01:30:00Z', 300, 1)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('963a23c4-42da-5cb1-a426-76d683a119a8', '00000000-0000-0000-0000-000000000104', '298763b8-6641-5cfb-94a9-47d5ce5f5ec8', 0, '2026-12-18T01:30:00Z', '2026-12-18T06:30:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('a31c9693-2c3b-566f-b611-e313d3dccc76', 'Прилёт в Петропавловск и переезд к вулканам', '2026-12-16T03:00:00Z', 240, 0)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('0f59f9bb-5519-55db-bf26-e3579b7b7d31', '00000000-0000-0000-0000-000000000105', 'a31c9693-2c3b-566f-b611-e313d3dccc76', 0, '2026-12-16T03:00:00Z', '2026-12-16T07:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('d070e929-2584-5bb8-beba-758ef86ad993', 'Восхождение на Авачинский вулкан', '2026-12-16T20:00:00Z', 480, 4)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('261bc0b6-e12e-5c6a-967a-9e26610c9b8a', '00000000-0000-0000-0000-000000000105', 'd070e929-2584-5bb8-beba-758ef86ad993', 0, '2026-12-16T20:00:00Z', '2026-12-17T04:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('f917e574-7eef-57e1-8579-eb60d06f2858', 'Купание в горячих источниках', '2026-12-18T00:00:00Z', 180, 3)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('edcd1fe3-d1f2-500b-9c40-c6547962996a', '00000000-0000-0000-0000-000000000105', 'f917e574-7eef-57e1-8579-eb60d06f2858', 0, '2026-12-18T00:00:00Z', '2026-12-18T03:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('ffc18129-7b0c-5476-99b4-7f246fba3141', 'Морская прогулка к островам', '2026-12-18T21:00:00Z', 360, 1)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('1d7d11bc-79b5-50e0-9352-ac421c892621', '00000000-0000-0000-0000-000000000105', 'ffc18129-7b0c-5476-99b4-7f246fba3141', 0, '2026-12-18T21:00:00Z', '2026-12-19T03:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('fbe08bff-6a17-5e7f-b4a4-7560f4d9d01f', 'Заселение и прогулка по набережной', '2026-12-16T13:00:00Z', 120, 3)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('72ee5582-7dd7-5078-9811-4b65c502f175', '00000000-0000-0000-0000-000000000106', 'fbe08bff-6a17-5e7f-b4a4-7560f4d9d01f', 0, '2026-12-16T13:00:00Z', '2026-12-16T15:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('c48e71d2-7e47-522f-b723-409b3b6c30aa', 'Экскурсия в Красную Поляну', '2026-12-17T06:00:00Z', 360, 1)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('fed1f73f-e37d-58fa-9e9a-0953d4f1e06c', '00000000-0000-0000-0000-000000000106', 'c48e71d2-7e47-522f-b723-409b3b6c30aa', 0, '2026-12-17T06:00:00Z', '2026-12-17T12:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('bd5e80a2-db5e-55ef-9f0a-78e100677653', 'Подъём на Роза Хутор', '2026-12-18T07:00:00Z', 240, 4)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('0f3e5074-3d77-5e86-b698-7a395643dbd8', '00000000-0000-0000-0000-000000000106', 'bd5e80a2-db5e-55ef-9f0a-78e100677653', 0, '2026-12-18T07:00:00Z', '2026-12-18T11:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('9d4b599a-5590-5206-b5e4-d345fd0468cd', 'Морская прогулка вдоль Сочи', '2026-12-19T08:00:00Z', 180, 1)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('c278fc12-6bda-5cc4-bf00-484e3e115a61', '00000000-0000-0000-0000-000000000106', '9d4b599a-5590-5206-b5e4-d345fd0468cd', 0, '2026-12-19T08:00:00Z', '2026-12-19T11:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('452a444d-4bcd-5c9c-9858-84dda2822ff4', 'Приезд в Мурманск и обзорная экскурсия', '2026-12-16T12:00:00Z', 180, 1)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('89f6889f-47d9-563d-a911-7b84418156b5', '00000000-0000-0000-0000-000000000107', '452a444d-4bcd-5c9c-9858-84dda2822ff4', 0, '2026-12-16T12:00:00Z', '2026-12-16T15:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('5f8112b5-810c-5032-9a3b-25cc7307c9d5', 'Погоня за северным сиянием', '2026-12-17T17:00:00Z', 300, 4)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('dc3c84ed-0b90-5149-910e-5f120cd08e7c', '00000000-0000-0000-0000-000000000107', '5f8112b5-810c-5032-9a3b-25cc7307c9d5', 0, '2026-12-17T17:00:00Z', '2026-12-17T22:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('4168c069-5a6b-5805-9211-8c392df4f0ec', 'Прогулка к Териберке', '2026-12-18T06:00:00Z', 360, 1)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('f5a15f2b-4059-5739-8d38-5b5bd377598b', '00000000-0000-0000-0000-000000000107', '4168c069-5a6b-5805-9211-8c392df4f0ec', 0, '2026-12-18T06:00:00Z', '2026-12-18T12:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('44b5d1f1-4ead-5406-a375-a49e8722d5a7', 'Ужин с крабами', '2026-12-19T16:00:00Z', 120, 2)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('15eb0983-ec02-5157-9c10-0c6c17d1027b', '00000000-0000-0000-0000-000000000107', '44b5d1f1-4ead-5406-a375-a49e8722d5a7', 0, '2026-12-19T16:00:00Z', '2026-12-19T18:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('194cebbc-4215-599a-ab52-85e6a34cda7a', 'Трансфер в Приэльбрусье', '2026-12-16T12:00:00Z', 240, 0)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('95c11cef-81e3-5a7f-beef-6250b9f556e1', '00000000-0000-0000-0000-000000000108', '194cebbc-4215-599a-ab52-85e6a34cda7a', 0, '2026-12-16T12:00:00Z', '2026-12-16T16:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('df163f21-ba53-5291-bb5c-8cba8b6eff82', 'Канатная дорога на Эльбрус', '2026-12-17T06:00:00Z', 300, 4)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('92622711-660d-526b-b805-b82e4b15465f', '00000000-0000-0000-0000-000000000108', 'df163f21-ba53-5291-bb5c-8cba8b6eff82', 0, '2026-12-17T06:00:00Z', '2026-12-17T11:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('87bd62c8-9666-5c3d-b971-16000e75604a', 'Чегемские водопады', '2026-12-18T06:00:00Z', 360, 1)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('9703a2e2-90ff-54dc-82a0-77239a33070b', '00000000-0000-0000-0000-000000000108', '87bd62c8-9666-5c3d-b971-16000e75604a', 0, '2026-12-18T06:00:00Z', '2026-12-18T12:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('ddf77d82-ecfa-550e-8933-adf61e0b296e', 'Вечер у костра', '2026-12-19T17:00:00Z', 120, 3)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('9684cf5e-1999-5589-a1cd-5390bae15bd5', '00000000-0000-0000-0000-000000000108', 'ddf77d82-ecfa-550e-8933-adf61e0b296e', 0, '2026-12-19T17:00:00Z', '2026-12-19T19:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('5ea259d0-ddce-534a-becc-a79c2e9d4e98', 'Обзорная прогулка по Калининграду', '2026-12-16T13:00:00Z', 180, 1)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('578962ce-2ae5-55b4-86a3-122c35251d91', '00000000-0000-0000-0000-000000000109', '5ea259d0-ddce-534a-becc-a79c2e9d4e98', 0, '2026-12-16T13:00:00Z', '2026-12-16T16:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('5151c85f-4515-53a9-8255-0f81c1048a1b', 'Куршская коса', '2026-12-17T07:00:00Z', 360, 1)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('5cf258cb-abde-5941-a1c6-01b9a6ac9f74', '00000000-0000-0000-0000-000000000109', '5151c85f-4515-53a9-8255-0f81c1048a1b', 0, '2026-12-17T07:00:00Z', '2026-12-17T13:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('0c3c185b-9548-529d-9996-b3aaeaa6031d', 'Светлогорск и побережье', '2026-12-18T08:00:00Z', 300, 1)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('aca98179-3cc2-5e18-bc89-5aa0656e6d00', '00000000-0000-0000-0000-000000000109', '0c3c185b-9548-529d-9996-b3aaeaa6031d', 0, '2026-12-18T08:00:00Z', '2026-12-18T13:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('90db30e8-44fa-5b15-859d-14762042dd78', 'Дегустация в янтарной мастерской', '2026-12-19T10:00:00Z', 120, 4)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('ac3e7832-2cc0-5b96-b060-aee9fed36008', '00000000-0000-0000-0000-000000000109', '90db30e8-44fa-5b15-859d-14762042dd78', 0, '2026-12-19T10:00:00Z', '2026-12-19T12:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('cc954f6f-d16d-5fce-9c41-5d4a4c42ade8', 'Прилёт в Стамбул и заселение', '2026-12-16T12:00:00Z', 180, 0)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('96e54473-44d9-5aac-a803-3255e1007eed', '00000000-0000-0000-0000-000000000110', 'cc954f6f-d16d-5fce-9c41-5d4a4c42ade8', 0, '2026-12-16T12:00:00Z', '2026-12-16T15:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('bfd55662-c27a-5033-b10f-c3ed5a8580e6', 'Исторический центр Стамбула', '2026-12-17T06:00:00Z', 360, 1)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('3a8aa334-a293-5717-8a6d-2389919f44e3', '00000000-0000-0000-0000-000000000110', 'bfd55662-c27a-5033-b10f-c3ed5a8580e6', 0, '2026-12-17T06:00:00Z', '2026-12-17T12:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('934321df-6a4d-526f-8621-7463d7731cf2', 'Перелёт в Каппадокию', '2026-12-18T05:00:00Z', 180, 0)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('0a6534de-e554-5938-b955-aee29b429319', '00000000-0000-0000-0000-000000000110', '934321df-6a4d-526f-8621-7463d7731cf2', 0, '2026-12-18T05:00:00Z', '2026-12-18T08:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('4aa688c5-225c-5794-b3b0-fad41ae23d3c', 'Полёт на воздушном шаре', '2026-12-19T02:00:00Z', 180, 4)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('837b10f0-d766-5765-a333-7eb25bfde501', '00000000-0000-0000-0000-000000000110', '4aa688c5-225c-5794-b3b0-fad41ae23d3c', 0, '2026-12-19T02:00:00Z', '2026-12-19T05:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('e8f78235-b1c4-5e1c-9c95-7a025f20862a', 'Прилёт в Хургаду и трансфер в отель', '2026-12-16T13:00:00Z', 180, 0)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('863b3d5d-d54d-547b-93f8-0d06dc106874', '00000000-0000-0000-0000-000000000111', 'e8f78235-b1c4-5e1c-9c95-7a025f20862a', 0, '2026-12-16T13:00:00Z', '2026-12-16T16:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('0ec040bd-f764-514f-9913-c3402c8ffdab', 'Экскурсия к пирамидам Гизы', '2026-12-17T05:00:00Z', 480, 1)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('6f421549-f4a1-5c27-b0b1-3375182fe45b', '00000000-0000-0000-0000-000000000111', '0ec040bd-f764-514f-9913-c3402c8ffdab', 0, '2026-12-17T05:00:00Z', '2026-12-17T13:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('9311ff0b-8444-5d1e-b220-2445a4f14e34', 'Снорклинг в Красном море', '2026-12-18T07:00:00Z', 300, 4)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('e71f1514-5822-5ece-9e64-8e8e8d748fd1', '00000000-0000-0000-0000-000000000111', '9311ff0b-8444-5d1e-b220-2445a4f14e34', 0, '2026-12-18T07:00:00Z', '2026-12-18T12:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('8fc18fb8-1df6-59c0-aa7a-00a3d1d81ed9', 'Восточный базар и ужин', '2026-12-19T15:00:00Z', 180, 2)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('d02be40f-a4d6-583c-895c-c412e7220987', '00000000-0000-0000-0000-000000000111', '8fc18fb8-1df6-59c0-aa7a-00a3d1d81ed9', 0, '2026-12-19T15:00:00Z', '2026-12-19T18:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('ca630198-417f-5bfb-a9eb-8cb97f499e7a', 'Прилёт в Дубай и обзорная экскурсия', '2026-12-16T11:00:00Z', 240, 1)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('c0f996f4-cd04-565a-a455-eb59e39a216b', '00000000-0000-0000-0000-000000000112', 'ca630198-417f-5bfb-a9eb-8cb97f499e7a', 0, '2026-12-16T11:00:00Z', '2026-12-16T15:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('0db9e399-441f-552d-af44-ab98d4b6a676', 'Подъём на Бурдж-Халифу', '2026-12-17T12:00:00Z', 120, 4)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('160f4596-9997-5bb3-b6d8-fdbc28e00800', '00000000-0000-0000-0000-000000000112', '0db9e399-441f-552d-af44-ab98d4b6a676', 0, '2026-12-17T12:00:00Z', '2026-12-17T14:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('b3b936b8-531e-553e-a854-5f48ff2cbb31', 'Сафари по пустыне', '2026-12-18T11:00:00Z', 300, 4)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('81c14069-618f-5eb0-9ba2-87ae9ae18ba0', '00000000-0000-0000-0000-000000000112', 'b3b936b8-531e-553e-a854-5f48ff2cbb31', 0, '2026-12-18T11:00:00Z', '2026-12-18T16:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('c39009dc-9031-5542-ab86-c963b974866b', 'Набережная Марины и круиз', '2026-12-19T14:00:00Z', 150, 2)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('886bb013-3413-5446-8692-41e1ee6351f1', '00000000-0000-0000-0000-000000000112', 'c39009dc-9031-5542-ab86-c963b974866b', 0, '2026-12-19T14:00:00Z', '2026-12-19T16:30:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('70c5af25-981c-5df5-8d5b-4e5665d7a0dd', 'Прилёт на Пхукет и заселение', '2026-12-16T08:00:00Z', 180, 0)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('916313c8-430e-5ffa-8e02-383631bf790b', '00000000-0000-0000-0000-000000000113', '70c5af25-981c-5df5-8d5b-4e5665d7a0dd', 0, '2026-12-16T08:00:00Z', '2026-12-16T11:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('86d698c5-d223-5f0a-b296-2e9b0b9500b4', 'Морская экскурсия по островам', '2026-12-17T01:00:00Z', 360, 1)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('b73d45b5-9fae-5410-8464-7896e9847281', '00000000-0000-0000-0000-000000000113', '86d698c5-d223-5f0a-b296-2e9b0b9500b4', 0, '2026-12-17T01:00:00Z', '2026-12-17T07:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('966ad2c1-1cb2-5362-84ef-3a99844b17f5', 'Буддийские храмы и Старый город', '2026-12-18T02:00:00Z', 240, 1)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('e81751bb-9142-5bad-a639-3a4a4734345c', '00000000-0000-0000-0000-000000000113', '966ad2c1-1cb2-5362-84ef-3a99844b17f5', 0, '2026-12-18T02:00:00Z', '2026-12-18T06:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('8aff19f0-0a9e-578e-8144-3d3bfad0b6ca', 'Тайский ужин и шоу', '2026-12-19T12:00:00Z', 180, 2)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('b3758e8f-8f2a-5a03-9a94-4b45f93cf00b', '00000000-0000-0000-0000-000000000113', '8aff19f0-0a9e-578e-8144-3d3bfad0b6ca', 0, '2026-12-19T12:00:00Z', '2026-12-19T15:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('af5bec95-4f02-505e-b4c5-8b6117871664', 'Прилёт в Париж и прогулка по Сене', '2026-12-16T14:00:00Z', 180, 1)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('9f19b70a-76d0-5672-9f2e-5738a64f30e8', '00000000-0000-0000-0000-000000000114', 'af5bec95-4f02-505e-b4c5-8b6117871664', 0, '2026-12-16T14:00:00Z', '2026-12-16T17:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('ce836d79-c5d2-5c5e-a0d8-9815134511d6', 'Лувр и Елисейские поля', '2026-12-17T08:00:00Z', 360, 1)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('d30b58bb-6abd-5ce5-a44f-eae3c1e1d4a5', '00000000-0000-0000-0000-000000000114', 'ce836d79-c5d2-5c5e-a0d8-9815134511d6', 0, '2026-12-17T08:00:00Z', '2026-12-17T14:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('a597410d-b154-5c3d-825b-8e38a4a8a6f0', 'Версаль', '2026-12-18T08:00:00Z', 360, 1)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('c1db0f73-b158-5d52-bea9-60a6076f3003', '00000000-0000-0000-0000-000000000114', 'a597410d-b154-5c3d-825b-8e38a4a8a6f0', 0, '2026-12-18T08:00:00Z', '2026-12-18T14:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('a9e46498-7148-50b0-a441-78b44c4caed8', 'Ужин в Латинском квартале', '2026-12-19T18:00:00Z', 120, 2)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('1db8a884-7322-5849-9983-78d3b2f44a13', '00000000-0000-0000-0000-000000000114', 'a9e46498-7148-50b0-a441-78b44c4caed8', 0, '2026-12-19T18:00:00Z', '2026-12-19T20:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('976fb180-ba68-58b7-985e-b7f3718e9fd9', 'Прилёт в Рим и вечерняя прогулка', '2026-12-16T14:00:00Z', 180, 1)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('87cdbf2c-a851-5f9e-bb9b-820431ff7cd1', '00000000-0000-0000-0000-000000000115', '976fb180-ba68-58b7-985e-b7f3718e9fd9', 0, '2026-12-16T14:00:00Z', '2026-12-16T17:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('7d567066-39a7-5959-bcf6-ece42f4af46f', 'Колизей и Римский форум', '2026-12-17T08:00:00Z', 300, 1)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('fce36679-d45c-5b2b-bfd2-2fcfa1bf9574', '00000000-0000-0000-0000-000000000115', '7d567066-39a7-5959-bcf6-ece42f4af46f', 0, '2026-12-17T08:00:00Z', '2026-12-17T13:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('e2b2bddb-1a84-5db7-bc13-eb98cc4444db', 'Переезд во Флоренцию', '2026-12-18T07:00:00Z', 240, 0)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('daff9be0-fed6-5253-90a0-44dfe5f9046c', '00000000-0000-0000-0000-000000000115', 'e2b2bddb-1a84-5db7-bc13-eb98cc4444db', 0, '2026-12-18T07:00:00Z', '2026-12-18T11:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
insert into events (uuid, name, datetime, duration, type) values ('e74c71ba-23a3-548a-80be-2c35fb4e0228', 'Венеция и гондолы', '2026-12-19T09:00:00Z', 360, 1)
on conflict (uuid) do update set name=excluded.name, datetime=excluded.datetime, duration=excluded.duration, type=excluded.type;
insert into tour_journal (uuid, tours_uuid, events_uuid, status, start_date, finish_date, reminder_sent)
values ('29fbf492-2ddf-55be-be17-739764ab841e', '00000000-0000-0000-0000-000000000115', 'e74c71ba-23a3-548a-80be-2c35fb4e0228', 0, '2026-12-19T09:00:00Z', '2026-12-19T15:00:00Z', false)
on conflict (uuid) do update set tours_uuid=excluded.tours_uuid, events_uuid=excluded.events_uuid, status=excluded.status, start_date=excluded.start_date, finish_date=excluded.finish_date, reminder_sent=false;
