-- Договоры-заявки на туры: расширение существующей таблицы contracts.
-- Старые договоры CN-2026-* продолжают работать для входа туристов по договору.

alter table contracts add column if not exists tour_uuid varchar(36);
alter table contracts add column if not exists tourists_count integer;
alter table contracts add column if not exists customer_tg_id bigint;
alter table contracts add column if not exists total_price numeric(12, 2);
alter table contracts add column if not exists status varchar(20);
alter table contracts add column if not exists created_at timestamp with time zone;
alter table contracts add column if not exists paid_at timestamp with time zone;
alter table contracts add column if not exists notification_sent_at timestamp with time zone;

alter table contracts
    add constraint fk_contracts_tour foreign key (tour_uuid) references tours (uuid);
alter table contracts
    add constraint chk_contracts_tourists_count check (tourists_count is null or tourists_count >= 1);
alter table contracts
    add constraint chk_contracts_total_price check (total_price is null or total_price >= 0);

create index if not exists idx_contracts_tour on contracts (tour_uuid);
create index if not exists idx_contracts_status on contracts (status);
create index if not exists idx_contracts_created on contracts (created_at);

create table if not exists contract_tourists (
    uuid varchar(36) primary key,
    contract_id varchar(36) not null references contracts (uuid) on delete cascade,
    full_name varchar(100) not null,
    position_no integer not null,
    constraint uq_contract_tourist_position unique (contract_id, position_no)
);

create index if not exists idx_contract_tourists_contract on contract_tourists (contract_id);
