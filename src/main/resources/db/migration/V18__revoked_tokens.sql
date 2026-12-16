-- V18: отозванные JWT (logout). Записи удаляются при истечении срока токена.
create table if not exists revoked_tokens (
    jti varchar(64) primary key,
    expires_at timestamp with time zone not null
);

create index if not exists idx_revoked_tokens_expires_at on revoked_tokens (expires_at);
