-- MIT source compatibility note: the business model is ported from the fakawang project.
-- This migration is non-destructive and may be executed repeatedly on MySQL 8.
set names utf8mb4;

create table if not exists shop_setting (
  setting_key varchar(64) primary key,
  setting_value longtext not null,
  description varchar(255) not null default '',
  update_time timestamp not null default current_timestamp on update current_timestamp
) engine=InnoDB default charset=utf8mb4;

create table if not exists shop_user_group (
  id bigint primary key auto_increment, name varchar(64) not null, icon varchar(255),
  discount decimal(6,3) not null default 1.000, cost decimal(10,2) not null default 0,
  recharge_threshold decimal(12,2) not null default 0, enabled boolean not null default true,
  unique key uk_shop_user_group_name(name)
) engine=InnoDB default charset=utf8mb4;

create table if not exists shop_business_level (
  id bigint primary key auto_increment, name varchar(64) not null, icon varchar(255),
  cost decimal(10,2) not null default 0, accrual decimal(6,3) not null default 0,
  substation boolean not null default false, top_domain boolean not null default false,
  supplier boolean not null default false, price decimal(10,2) not null default 0, enabled boolean not null default true,
  unique key uk_shop_business_level_name(name)
) engine=InnoDB default charset=utf8mb4;

create table if not exists shop_account (
  user_id bigint primary key, balance decimal(14,2) not null default 0, coin decimal(14,2) not null default 0,
  integral bigint not null default 0, recharge_total decimal(14,2) not null default 0,
  parent_user_id bigint, user_group_id bigint, business_level_id bigint, api_key varchar(64),
  real_name varchar(32), alipay varchar(128), wechat_qr varchar(512), settlement_type varchar(16) not null default 'ALIPAY',
  status varchar(16) not null default 'ACTIVE', create_time timestamp not null default current_timestamp,
  constraint fk_shop_account_user foreign key(user_id) references app_user(id),
  unique key uk_shop_account_api_key(api_key)
) engine=InnoDB default charset=utf8mb4;

create table if not exists shop_business (
  id bigint primary key auto_increment, user_id bigint not null, shop_name varchar(64) not null,
  title varchar(128) not null default '', notice text, service_qq varchar(32), service_url varchar(255),
  subdomain varchar(64), top_domain varchar(128), master_display boolean not null default true,
  status varchar(16) not null default 'ACTIVE', create_time timestamp not null default current_timestamp,
  unique key uk_shop_business_user(user_id), constraint fk_shop_business_user foreign key(user_id) references app_user(id)
) engine=InnoDB default charset=utf8mb4;

create table if not exists shop_category (
  id bigint primary key auto_increment, owner_user_id bigint, name varchar(64) not null, icon varchar(255),
  sort_order int not null default 0, enabled boolean not null default true, hidden boolean not null default false,
  user_level_config json, create_time timestamp not null default current_timestamp,
  index idx_shop_category_owner(owner_user_id, enabled, sort_order)
) engine=InnoDB default charset=utf8mb4;

create table if not exists shop_product (
  id bigint primary key auto_increment, category_id bigint not null, owner_user_id bigint,
  name varchar(128) not null, description longtext, cover_url varchar(512),
  factory_price decimal(10,2) not null default 0, price decimal(10,2) not null,
  member_price decimal(10,2), status varchar(16) not null default 'ON_SALE', sort_order int not null default 0,
  api_enabled boolean not null default false, api_code varchar(64), delivery_way varchar(16) not null default 'AUTO',
  delivery_mode varchar(16) not null default 'RANDOM', delivery_message text, contact_type varchar(16) not null default 'ANY',
  query_password_required boolean not null default false, coupon_enabled boolean not null default true,
  seckill_enabled boolean not null default false, seckill_start timestamp null, seckill_end timestamp null,
  wholesale_enabled boolean not null default false, wholesale_rules json, inventory_hidden boolean not null default false,
  leave_message text, recommended boolean not null default false, send_email boolean not null default false,
  login_required boolean not null default false, purchase_count bigint not null default 0,
  widgets json, level_prices json, level_disabled json, minimum int not null default 1, maximum int not null default 0,
  shared_store_id bigint, shared_code varchar(64), shared_premium decimal(10,2) not null default 0,
  shared_premium_type varchar(16) not null default 'FIXED', shared_sync boolean not null default false,
  hidden boolean not null default false, config json, create_time timestamp not null default current_timestamp,
  update_time timestamp not null default current_timestamp on update current_timestamp,
  constraint fk_shop_product_category foreign key(category_id) references shop_category(id),
  index idx_shop_product_public(category_id,status,hidden,sort_order)
) engine=InnoDB default charset=utf8mb4;

create table if not exists shop_card (
  id bigint primary key auto_increment, owner_user_id bigint, product_id bigint not null,
  card_no text, secret text not null, status varchar(16) not null default 'AVAILABLE', order_id bigint,
  note varchar(255), race varchar(64), create_time timestamp not null default current_timestamp,
  purchase_time timestamp null, constraint fk_shop_card_product foreign key(product_id) references shop_product(id),
  index idx_shop_card_stock(product_id,status,id)
) engine=InnoDB default charset=utf8mb4;

create table if not exists shop_coupon (
  id bigint primary key auto_increment, code varchar(32) not null, product_id bigint, category_id bigint,
  owner_user_id bigint, money decimal(10,2) not null, mode varchar(16) not null default 'FIXED',
  status varchar(16) not null default 'AVAILABLE', expire_time timestamp null, used_time timestamp null,
  trade_no varchar(32), note varchar(64), life int not null default 1, use_life int not null default 0,
  race varchar(64), create_time timestamp not null default current_timestamp,
  unique key uk_shop_coupon_code(code), index idx_shop_coupon_scope(product_id,category_id,status)
) engine=InnoDB default charset=utf8mb4;

create table if not exists shop_payment_method (
  id bigint primary key auto_increment, name varchar(32) not null, icon varchar(255), code varchar(32) not null,
  product_enabled boolean not null default false, recharge_enabled boolean not null default false,
  handler varchar(64) not null, plugin_config json, sort_order int not null default 0,
  equipment varchar(16) not null default 'ALL', cost decimal(10,3) not null default 0,
  cost_type varchar(16) not null default 'FIXED', create_time timestamp not null default current_timestamp,
  unique key uk_shop_payment_code(code)
) engine=InnoDB default charset=utf8mb4;

create table if not exists shop_order (
  id bigint primary key auto_increment, trade_no varchar(32) not null, buyer_user_id bigint, merchant_user_id bigint,
  product_id bigint not null, product_name varchar(128) not null, quantity int not null,
  product_amount decimal(10,2) not null, discount_amount decimal(10,2) not null default 0,
  fee decimal(10,2) not null default 0, premium decimal(10,2) not null default 0,
  total_amount decimal(10,2) not null, rent decimal(10,2) not null default 0,
  payment_method_id bigint not null, coupon_id bigint, preselected_card_id bigint,
  status varchar(16) not null default 'UNPAID', delivery_status varchar(16) not null default 'PENDING',
  delivered_secret longtext, query_password varchar(64), contact varchar(128), widgets json,
  pay_url varchar(1024), promoter_user_id bigint, rebate decimal(10,2) not null default 0,
  create_ip varchar(64), create_device varchar(16), create_time timestamp not null default current_timestamp,
  pay_time timestamp null, expire_time timestamp null,
  unique key uk_shop_order_trade(trade_no), index idx_shop_order_buyer(buyer_user_id,create_time),
  index idx_shop_order_merchant(merchant_user_id,create_time), index idx_shop_order_contact(contact,create_time),
  constraint fk_shop_order_product foreign key(product_id) references shop_product(id),
  constraint fk_shop_order_payment foreign key(payment_method_id) references shop_payment_method(id)
) engine=InnoDB default charset=utf8mb4;

create table if not exists shop_order_option (
  order_id bigint primary key, option_data json,
  constraint fk_shop_order_option_order foreign key(order_id) references shop_order(id) on delete cascade
) engine=InnoDB default charset=utf8mb4;

create table if not exists shop_order_notice_task (
  id bigint primary key auto_increment, order_id bigint not null, recipient varchar(255) not null,
  subject varchar(255) not null, content longtext not null, status varchar(16) not null default 'PENDING',
  attempts int not null default 0, next_attempt_at timestamp not null, last_error varchar(500),
  create_time timestamp not null default current_timestamp,
  update_time timestamp not null default current_timestamp on update current_timestamp,
  unique key uk_shop_notice_order(order_id), index idx_shop_notice_pending(status,next_attempt_at),
  constraint fk_shop_notice_order foreign key(order_id) references shop_order(id) on delete cascade
) engine=InnoDB default charset=utf8mb4;

create table if not exists shop_bill (
  id bigint primary key auto_increment, user_id bigint not null, amount decimal(14,2) not null,
  balance_after decimal(14,2) not null, direction varchar(8) not null, currency varchar(16) not null default 'BALANCE',
  type varchar(32) not null, trade_no varchar(32), log varchar(255) not null, create_time timestamp not null default current_timestamp,
  index idx_shop_bill_user(user_id,create_time)
) engine=InnoDB default charset=utf8mb4;

create table if not exists shop_recharge (
  id bigint primary key auto_increment, trade_no varchar(32) not null, user_id bigint not null,
  amount decimal(14,2) not null, actual_amount decimal(14,2) not null, payment_method_id bigint not null,
  status varchar(16) not null default 'UNPAID', pay_url varchar(1024), create_time timestamp not null default current_timestamp,
  pay_time timestamp null, unique key uk_shop_recharge_trade(trade_no)
) engine=InnoDB default charset=utf8mb4;

create table if not exists shop_cash (
  id bigint primary key auto_increment, user_id bigint not null, amount decimal(14,2) not null,
  fee decimal(10,2) not null default 0, mode varchar(16) not null default 'MANUAL', channel varchar(16) not null,
  account varchar(255), status varchar(16) not null default 'PROCESSING', message varchar(255),
  create_time timestamp not null default current_timestamp, arrive_time timestamp null,
  index idx_shop_cash_status(status,create_time)
) engine=InnoDB default charset=utf8mb4;

create table if not exists shop_shared_store (
  id bigint primary key auto_increment, type varchar(16) not null, name varchar(64) not null, domain varchar(255) not null,
  app_id varchar(128), app_key varchar(255), balance decimal(14,2) not null default 0,
  enabled boolean not null default true, create_time timestamp not null default current_timestamp
) engine=InnoDB default charset=utf8mb4;

create table if not exists shop_user_product (
  id bigint primary key auto_increment, user_id bigint not null, product_id bigint not null,
  price decimal(10,2), enabled boolean not null default true, config json,
  unique key uk_shop_user_product(user_id,product_id)
) engine=InnoDB default charset=utf8mb4;

create table if not exists shop_admin_log (
  id bigint primary key auto_increment, admin_user_id bigint, module varchar(32) not null,
  action varchar(64) not null, target_id varchar(64), detail text, ip varchar(64), create_time timestamp not null default current_timestamp,
  index idx_shop_admin_log_time(create_time)
) engine=InnoDB default charset=utf8mb4;

insert into shop_setting(setting_key,setting_value,description) values
 ('shop_name','小李 Pet 发卡商城','商城名称'),('shop_notice','欢迎来到陪伴型社区发卡商城','商城公告'),
 ('shop_status','OPEN','营业状态'),('rebate_level_1','0','一级返利比例'),
 ('rebate_level_2','0','二级返利比例'),('rebate_level_3','0','三级返利比例')
on duplicate key update description=values(description);

update shop_payment_method set product_enabled=false where code='balance';

insert into shop_payment_method(name,icon,code,product_enabled,recharge_enabled,handler,sort_order,equipment,cost,cost_type)
values
 ('易支付','易','epay',true,false,'EPAY',10,'ALL',0,'FIXED'),
 ('支付宝','支','alipay',true,false,'EPAY',20,'ALL',0,'FIXED'),
 ('微信支付','微','wxpay',true,false,'EPAY',30,'ALL',0,'FIXED')
on duplicate key update name=values(name),icon=values(icon),handler=values(handler),product_enabled=true,sort_order=values(sort_order);

insert into shop_business_level(name,cost,accrual,substation,top_domain,supplier,price) values
 ('体验版',0,0,false,false,false,0),('普通版',0,0.05,true,false,false,99),('专业版',0,0.10,true,true,true,299)
on duplicate key update name=values(name);

insert into shop_user_group(name,discount,cost,recharge_threshold) values
 ('普通会员',1.000,0,0),('青铜会员',0.980,0,100),('白银会员',0.950,0,500),
 ('黄金会员',0.920,0,1000),('钻石会员',0.880,0,5000),('至尊会员',0.850,0,10000)
on duplicate key update name=values(name);
