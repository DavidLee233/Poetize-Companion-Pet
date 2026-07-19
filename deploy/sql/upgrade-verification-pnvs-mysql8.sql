set names utf8mb4;

alter table verification_delivery_config
  add column sms_provider varchar(32) not null default 'WEBHOOK' after sms_enabled,
  add column aliyun_access_key_id varchar(128) not null default '' after sms_webhook_token_cipher,
  add column aliyun_access_key_secret_cipher text after aliyun_access_key_id,
  add column aliyun_sign_name varchar(128) not null default '' after aliyun_access_key_secret_cipher,
  add column aliyun_template_code varchar(64) not null default '' after aliyun_sign_name;
