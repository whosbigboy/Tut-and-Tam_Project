-- V17: окончание группы синхронизируем с окончанием последнего мероприятия её программы.
update groups g
set finish_date = sub.program_end
from (
    select groups_uuid, max(finish_date) as program_end
    from group_program_items
    group by groups_uuid
) sub
where g.uuid = sub.groups_uuid
  and sub.program_end is not null
  and g.start_date is not null;
