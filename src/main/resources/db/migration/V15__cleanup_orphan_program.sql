-- V15: чистим осиротевшие пункты шаблонов удалённых туров.
delete from tour_program_items p
where not exists (select 1 from tours t where t.uuid = p.tours_uuid);

delete from group_program_items p
where not exists (select 1 from groups g where g.uuid = p.groups_uuid);
