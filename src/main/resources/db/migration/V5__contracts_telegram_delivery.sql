-- V5: открытый номер договора, Telegram username/tg_id у туристов,
-- ожидающие Telegram-уведомления и email покупателя.
-- Старые договоры (CN-2026-*, ТУР-*) остаются в contracts.num и находятся
-- после нормализации регистра/пробелов/дефисов.

alter table contracts rename column num_hash to num;

alter table contracts add column if not exists customer_email varchar(100);
alter table contracts add column if not exists customer_tg_username varchar(100);
alter table contracts add column if not exists buyer_tourist_uuid varchar(36);

alter table contracts
    add constraint fk_contracts_buyer foreign key (buyer_tourist_uuid) references tourists (uuid) on delete set null;

alter table contracts drop column if exists customer_tg_id;

create index if not exists idx_contracts_customer_username on contracts (customer_tg_username);

alter table tourists add column if not exists tg_username varchar(100);
alter table tourists add column if not exists tg_id bigint;

-- Переносим старые числовые social_id (chat id) в tg_id, затем убираем social_id у туристов.
update tourists
set tg_id = cast(social_id as bigint)
where tg_id is null
  and social_id is not null
  and social_id ~ '^[0-9]+$';

alter table tourists drop column if exists social_id;

create index if not exists idx_tourists_tg_username on tourists (lower(tg_username));
create unique index if not exists uq_tourists_tg_id on tourists (tg_id) where tg_id is not null;

create table if not exists pending_contract_notifications (
    uuid varchar(36) primary key,
    contract_id varchar(36) not null references contracts (uuid) on delete cascade,
    tourist_id varchar(36) not null references tourists (uuid) on delete cascade,
    kind varchar(40) not null,
    created_at timestamp with time zone not null,
    sent_at timestamp with time zone,
    constraint uq_pending_contract_kind unique (contract_id, kind)
);

create index if not exists idx_pending_notifications_tourist
    on pending_contract_notifications (tourist_id, sent_at);
create index if not exists idx_pending_notifications_contract
    on pending_contract_notifications (contract_id);
