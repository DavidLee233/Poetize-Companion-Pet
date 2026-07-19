set names utf8mb4;

alter table interaction_notification modify actor_user_id bigint null;

create table if not exists shop_order_notice_task (
  id bigint primary key auto_increment, order_id bigint not null, recipient varchar(255) not null,
  subject varchar(255) not null, content longtext not null, status varchar(16) not null default 'PENDING',
  attempts int not null default 0, next_attempt_at timestamp not null, last_error varchar(500),
  create_time timestamp not null default current_timestamp,
  update_time timestamp not null default current_timestamp on update current_timestamp,
  unique key uk_shop_notice_order(order_id), index idx_shop_notice_pending(status,next_attempt_at),
  constraint fk_shop_notice_order foreign key(order_id) references shop_order(id) on delete cascade
) engine=InnoDB default charset=utf8mb4;

update shop_payment_method set product_enabled=false where code='balance';

insert into shop_payment_method(name,icon,code,product_enabled,recharge_enabled,handler,sort_order,equipment,cost,cost_type)
values
 ('易支付','易','epay',true,false,'EPAY',10,'ALL',0,'FIXED'),
 ('支付宝','支','alipay',true,false,'EPAY',20,'ALL',0,'FIXED'),
 ('微信支付','微','wxpay',true,false,'EPAY',30,'ALL',0,'FIXED')
on duplicate key update name=values(name),icon=values(icon),handler=values(handler),product_enabled=true,sort_order=values(sort_order);
