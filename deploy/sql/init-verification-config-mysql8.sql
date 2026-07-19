set names utf8mb4;

create table if not exists verification_delivery_config (
  id tinyint primary key,
  email_enabled boolean not null default false,
  smtp_host varchar(255) not null default '',
  smtp_port int not null default 465,
  smtp_username varchar(255) not null default '',
  smtp_password_cipher text,
  email_from varchar(255) not null default '',
  smtp_auth boolean not null default true,
  smtp_ssl_enabled boolean not null default true,
  smtp_starttls_enabled boolean not null default false,
  smtp_starttls_required boolean not null default false,
  sms_enabled boolean not null default false,
  sms_provider varchar(32) not null default 'WEBHOOK',
  sms_webhook_url varchar(1024) not null default '',
  sms_webhook_token_cipher text,
  aliyun_access_key_id varchar(128) not null default '',
  aliyun_access_key_secret_cipher text,
  aliyun_sign_name varchar(128) not null default '',
  aliyun_template_code varchar(64) not null default '',
  update_time timestamp not null default current_timestamp on update current_timestamp
) engine=InnoDB default charset=utf8mb4;

insert into verification_delivery_config(id) values(1)
on duplicate key update id=values(id);

create table if not exists verification_delivery_task (
  id bigint primary key auto_increment,
  delivery_type varchar(16) not null,
  target varchar(128) not null,
  code varchar(16) not null,
  scene varchar(32) not null,
  status varchar(16) not null default 'PENDING',
  attempts int not null default 0,
  last_error varchar(500),
  next_attempt_at timestamp not null,
  create_time timestamp not null,
  update_time timestamp not null,
  index idx_verification_delivery_task_poll(status,next_attempt_at)
) engine=InnoDB default charset=utf8mb4;
