set names utf8mb4;

create table if not exists oauth_provider_config (
    provider varchar(24) primary key,
    enabled boolean not null default false,
    client_id varchar(255) null,
    client_secret_cipher text null,
    create_time timestamp not null,
    update_time timestamp not null
) engine=InnoDB default charset=utf8mb4 collate=utf8mb4_unicode_ci;

insert ignore into oauth_provider_config (provider, enabled, create_time, update_time) values
('GITHUB', false, current_timestamp, current_timestamp),
('GITEE', false, current_timestamp, current_timestamp),
('GOOGLE', false, current_timestamp, current_timestamp),
('LINUX_DO', false, current_timestamp, current_timestamp);

create table if not exists user_oauth_identity (
    id bigint primary key auto_increment,
    user_id bigint not null,
    provider varchar(24) not null,
    provider_user_id varchar(255) not null,
    provider_username varchar(255) not null,
    provider_email varchar(255) null,
    provider_avatar varchar(1000) null,
    create_time timestamp not null,
    update_time timestamp not null,
    constraint fk_oauth_identity_user foreign key (user_id) references app_user(id) on delete cascade,
    unique key uk_oauth_provider_user (provider, provider_user_id),
    unique key uk_oauth_user_provider (user_id, provider)
) engine=InnoDB default charset=utf8mb4 collate=utf8mb4_unicode_ci;

create table if not exists oauth_login_state (
    state_hash char(64) primary key,
    provider varchar(24) not null,
    status varchar(24) not null,
    provider_user_id varchar(255) null,
    provider_username varchar(255) null,
    provider_email varchar(255) null,
    provider_avatar varchar(1000) null,
    user_id bigint null,
    app_access_token varchar(128) null,
    error_message varchar(500) null,
    expires_at timestamp not null,
    create_time timestamp not null,
    update_time timestamp not null,
    constraint fk_oauth_state_user foreign key (user_id) references app_user(id) on delete cascade,
    key idx_oauth_state_expiry (expires_at)
) engine=InnoDB default charset=utf8mb4 collate=utf8mb4_unicode_ci;
