-- V6: телефон туристов в едином формате 7XXXXXXXXXX и ожидающие уведомления
-- по каждому туристу договора (а не одно на договор).

update tourists
set phone_num = '7' || phone_num
where length(phone_num) = 10
  and phone_num ~ '^[0-9]{10}$';

update tourists
set phone_num = '7' || substring(phone_num from 2)
where length(phone_num) = 11
  and phone_num like '8%';

alter table pending_contract_notifications
    drop constraint if exists uq_pending_contract_kind;

alter table pending_contract_notifications
    add constraint uq_pending_contract_tourist_kind
        unique (contract_id, tourist_id, kind);
