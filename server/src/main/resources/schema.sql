create table if not exists app_user (
    id bigint primary key auto_increment,
    username varchar(64) not null unique,
    password_hash varchar(255) not null,
    phone_number varchar(32) unique null,
    email varchar(128) unique null,
    user_status boolean not null default true,
    gender int not null default 0,
    avatar varchar(255) null,
    introduction varchar(500) not null default '',
    user_type int not null default 2,
    user_level int not null default 1,
    create_time timestamp not null,
    update_time timestamp not null
);

create table if not exists oauth_provider_config (
    provider varchar(24) primary key,
    enabled boolean not null default false,
    client_id varchar(255) null,
    client_secret_cipher text null,
    create_time timestamp not null,
    update_time timestamp not null
);

insert into oauth_provider_config (provider, enabled, client_id, client_secret_cipher, create_time, update_time)
select 'GITHUB', false, null, null, current_timestamp, current_timestamp
where not exists (select 1 from oauth_provider_config where provider = 'GITHUB');
insert into oauth_provider_config (provider, enabled, client_id, client_secret_cipher, create_time, update_time)
select 'GITEE', false, null, null, current_timestamp, current_timestamp
where not exists (select 1 from oauth_provider_config where provider = 'GITEE');
insert into oauth_provider_config (provider, enabled, client_id, client_secret_cipher, create_time, update_time)
select 'GOOGLE', false, null, null, current_timestamp, current_timestamp
where not exists (select 1 from oauth_provider_config where provider = 'GOOGLE');
insert into oauth_provider_config (provider, enabled, client_id, client_secret_cipher, create_time, update_time)
select 'LINUX_DO', false, null, null, current_timestamp, current_timestamp
where not exists (select 1 from oauth_provider_config where provider = 'LINUX_DO');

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
);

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
    constraint fk_oauth_state_user foreign key (user_id) references app_user(id) on delete cascade
);

create table if not exists pet_species_config (
    species_code varchar(32) primary key,
    display_name varchar(64) not null,
    description varchar(255) not null default '',
    enabled boolean not null default true,
    sort_order int not null default 0,
    unlock_tier varchar(16) not null default 'BASIC',
    required_score int not null default 0,
    membership_only boolean not null default false
);

insert into pet_species_config (species_code, display_name, description, enabled, sort_order, unlock_tier, required_score, membership_only)
select 'CAT', '橘子猫', '有点贪睡但很亲人的基础伙伴', true, 10, 'BASIC', 0, false
where not exists (select 1 from pet_species_config where species_code = 'CAT');
insert into pet_species_config (species_code, display_name, description, enabled, sort_order, unlock_tier, required_score, membership_only)
select 'BUNNY', '垂耳兔', '胆小温柔、会认真听你说话', true, 20, 'INTERMEDIATE', 250, false
where not exists (select 1 from pet_species_config where species_code = 'BUNNY');
insert into pet_species_config (species_code, display_name, description, enabled, sort_order, unlock_tier, required_score, membership_only)
select 'FOX', '小赤狐', '机灵活泼的森林来客', true, 30, 'INTERMEDIATE', 600, false
where not exists (select 1 from pet_species_config where species_code = 'FOX');
insert into pet_species_config (species_code, display_name, description, enabled, sort_order, unlock_tier, required_score, membership_only)
select 'SLIME', '云朵团子', '软乎乎的奇妙生物', true, 40, 'ADVANCED', 1200, false
where not exists (select 1 from pet_species_config where species_code = 'SLIME');
insert into pet_species_config (species_code, display_name, description, enabled, sort_order, unlock_tier, required_score, membership_only)
select 'OWL', '星夜猫头鹰', '安静睿智的夜空守望者', true, 50, 'ADVANCED', 2000, false
where not exists (select 1 from pet_species_config where species_code = 'OWL');
insert into pet_species_config (species_code, display_name, description, enabled, sort_order, unlock_tier, required_score, membership_only)
select 'DRAGON', '翡翠幼龙', '勇敢又爱收藏亮晶晶宝物的小龙', true, 60, 'ADVANCED', 3200, false
where not exists (select 1 from pet_species_config where species_code = 'DRAGON');
insert into pet_species_config (species_code, display_name, description, enabled, sort_order, unlock_tier, required_score, membership_only)
select 'PHOENIX', '曜金凤凰', '披着晨曦火焰的尊贵伙伴', true, 70, 'PREMIUM', 0, true
where not exists (select 1 from pet_species_config where species_code = 'PHOENIX');
insert into pet_species_config (species_code, display_name, description, enabled, sort_order, unlock_tier, required_score, membership_only)
select 'UNICORN', '月光独角兽', '只在月色中显露星辉的梦幻伙伴', true, 80, 'PREMIUM', 0, true
where not exists (select 1 from pet_species_config where species_code = 'UNICORN');
insert into pet_species_config (species_code, display_name, description, enabled, sort_order, unlock_tier, required_score, membership_only)
select 'CELESTIAL_KOI', '星河锦鲤', '从银河游来的最高阶幸运生灵', true, 90, 'PREMIUM', 0, true
where not exists (select 1 from pet_species_config where species_code = 'CELESTIAL_KOI');

create table if not exists companion_pet (
    id bigint primary key auto_increment,
    user_id bigint not null unique,
    pet_name varchar(32) not null,
    species_code varchar(32) not null,
    pet_level int not null default 1,
    experience int not null default 0,
    mood int not null default 80,
    hunger int not null default 70,
    energy int not null default 80,
    last_daily_care_date date null,
    last_interaction_time timestamp null,
    create_time timestamp not null,
    update_time timestamp not null,
    constraint fk_companion_pet_user foreign key (user_id) references app_user(id),
    constraint fk_companion_pet_species foreign key (species_code) references pet_species_config(species_code)
);

create table if not exists user_pet_unlock (
    id bigint primary key auto_increment,
    user_id bigint not null,
    species_code varchar(32) not null,
    unlock_source varchar(24) not null,
    score_snapshot int not null default 0,
    create_time timestamp not null,
    constraint fk_pet_unlock_user foreign key (user_id) references app_user(id),
    constraint fk_pet_unlock_species foreign key (species_code) references pet_species_config(species_code),
    unique key uk_pet_unlock_user_species (user_id, species_code)
);

insert into user_pet_unlock (user_id, species_code, unlock_source, score_snapshot, create_time)
select p.user_id, p.species_code, 'LEGACY', 0, current_timestamp
from companion_pet p
join pet_species_config s on s.species_code = p.species_code
where p.species_code <> 'CAT' and s.membership_only = false
  and not exists (
    select 1 from user_pet_unlock u where u.user_id = p.user_id and u.species_code = p.species_code
  );

create table if not exists article_sort (
    id bigint primary key auto_increment,
    sort_name varchar(64) not null,
    sort_description varchar(255) not null default '',
    sort_type int not null default 0,
    priority int not null default 0
);

create table if not exists article_label (
    id bigint primary key auto_increment,
    sort_id bigint not null,
    label_name varchar(64) not null,
    label_description varchar(255) not null default '',
    constraint fk_article_label_sort foreign key (sort_id) references article_sort(id)
);

create table if not exists blog_article (
    id bigint primary key auto_increment,
    user_id bigint not null,
    sort_id bigint not null,
    label_id bigint not null,
    article_cover varchar(255) null,
    article_title varchar(255) not null,
    article_content longtext not null,
    video_url varchar(255) null,
    view_value varchar(255) null,
    tips varchar(255) null,
    view_type varchar(32) not null default 'PUBLIC',
    view_count int not null default 0,
    like_count int not null default 0,
    comment_status boolean not null default true,
    recommend_status boolean not null default false,
    create_time timestamp not null,
    update_time timestamp not null,
    constraint fk_blog_article_user foreign key (user_id) references app_user(id),
    constraint fk_blog_article_sort foreign key (sort_id) references article_sort(id),
    constraint fk_blog_article_label foreign key (label_id) references article_label(id)
);

create table if not exists article_comment (
    id bigint primary key auto_increment,
    source bigint not null,
    parent_comment_id bigint not null default 0,
    type varchar(32) not null,
    user_id bigint not null,
    parent_user_id bigint null,
    like_count int not null default 0,
    comment_content text not null,
    comment_info varchar(255) null,
    floor_comment_id bigint null,
    create_time timestamp not null,
    constraint fk_article_comment_user foreign key (user_id) references app_user(id)
);

create table if not exists photo_wall (
    id bigint primary key auto_increment,
    user_id bigint not null,
    photo_name varchar(255) not null,
    photo_url varchar(255) not null,
    photo_description varchar(500) not null default '',
    audit_status varchar(16) not null default 'PENDING',
    visible_status boolean not null default true,
    file_size bigint not null default 0,
    create_time timestamp not null,
    update_time timestamp not null,
    constraint fk_photo_wall_user foreign key (user_id) references app_user(id)
);

create table if not exists verification_code (
    id bigint primary key auto_increment,
    place varchar(128) not null,
    code_type varchar(16) not null,
    scene varchar(32) not null,
    code varchar(16) not null,
    used boolean not null default false,
    expires_at timestamp not null,
    create_time timestamp not null
);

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
);

insert into verification_delivery_config(id)
select 1 where not exists(select 1 from verification_delivery_config where id=1);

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
    update_time timestamp not null
);
create index if not exists idx_verification_delivery_task_poll
    on verification_delivery_task(status, next_attempt_at);

create table if not exists user_session (
    id bigint primary key auto_increment,
    access_token varchar(128) not null unique,
    user_id bigint not null,
    expires_at timestamp not null,
    create_time timestamp not null,
    constraint fk_user_session_user foreign key (user_id) references app_user(id)
);

create table if not exists article_like_record (
    id bigint primary key auto_increment,
    article_id bigint not null,
    user_id bigint not null,
    create_time timestamp not null,
    unique key uk_article_like (article_id, user_id),
    constraint fk_article_like_article foreign key (article_id) references blog_article(id),
    constraint fk_article_like_user foreign key (user_id) references app_user(id)
);

create table if not exists comment_like_record (
    id bigint primary key auto_increment,
    comment_id bigint not null,
    user_id bigint not null,
    create_time timestamp not null,
    unique key uk_comment_like (comment_id, user_id),
    constraint fk_comment_like_comment foreign key (comment_id) references article_comment(id),
    constraint fk_comment_like_user foreign key (user_id) references app_user(id)
);

create table if not exists article_reaction_record (
    id bigint primary key auto_increment,
    article_id bigint not null,
    user_id bigint not null,
    reaction_type varchar(32) not null,
    create_time timestamp not null,
    update_time timestamp not null,
    unique key uk_article_reaction (article_id, user_id, reaction_type),
    constraint fk_article_reaction_article foreign key (article_id) references blog_article(id),
    constraint fk_article_reaction_user foreign key (user_id) references app_user(id)
);

create table if not exists photo_like_record (
    id bigint primary key auto_increment,
    photo_id bigint not null,
    user_id bigint not null,
    create_time timestamp not null,
    unique key uk_photo_like (photo_id, user_id),
    constraint fk_photo_like_photo foreign key (photo_id) references photo_wall(id),
    constraint fk_photo_like_user foreign key (user_id) references app_user(id)
);

create table if not exists music_track (
    id bigint primary key auto_increment,
    title varchar(128) not null,
    artist varchar(128) not null,
    album varchar(128) not null default '',
    audio_url varchar(500) not null,
    cover_url varchar(500) null,
    lyrics text not null default '',
    duration_seconds int null,
    sort_order int not null default 0,
    enabled boolean not null default true,
    file_size bigint not null default 0,
    create_time timestamp not null,
    update_time timestamp not null
);

alter table music_track add column if not exists lyrics text not null default '';

create table if not exists game_config (
    game_code varchar(32) primary key,
    display_name varchar(64) not null,
    description varchar(255) not null default '',
    enabled boolean not null default true,
    gravity int not null default 42,
    jump_strength int not null default 64,
    obstacle_speed int not null default 3,
    gap_size int not null default 168
);

insert into game_config (game_code, display_name, description, enabled, gravity, jump_strength, obstacle_speed, gap_size)
select 'FLAPPY', '云端飞行', '点击或按空格帮助小伙伴穿过云柱。', true, 42, 64, 3, 168
where not exists (select 1 from game_config where game_code = 'FLAPPY');
insert into game_config (game_code, display_name, description, enabled, gravity, jump_strength, obstacle_speed, gap_size)
select 'MEMORY', '记忆翻牌', '翻开卡片找到全部相同伙伴，步数越少越好。', true, 40, 80, 6, 160
where not exists (select 1 from game_config where game_code = 'MEMORY');
insert into game_config (game_code, display_name, description, enabled, gravity, jump_strength, obstacle_speed, gap_size)
select 'REACTION', '反应挑战', '等待信号亮起后立刻点击，测试你的反应速度。', true, 35, 80, 3, 180
where not exists (select 1 from game_config where game_code = 'REACTION');
insert into game_config (game_code, display_name, description, enabled, gravity, jump_strength, obstacle_speed, gap_size)
select 'WHACK', '森林打地鼠', '在倒计时结束前找到不断冒头的小动物。', true, 30, 80, 4, 180
where not exists (select 1 from game_config where game_code = 'WHACK');
insert into game_config (game_code, display_name, description, enabled, gravity, jump_strength, obstacle_speed, gap_size)
select 'CATCH', '接住星星', '移动小篮子接住从夜空落下的星星。', true, 34, 80, 4, 180
where not exists (select 1 from game_config where game_code = 'CATCH');

create table if not exists game_score (
    id bigint primary key auto_increment,
    user_id bigint not null,
    game_code varchar(32) not null,
    score int not null default 0,
    duration_seconds int not null,
    create_time timestamp not null,
    constraint fk_game_score_user foreign key (user_id) references app_user(id),
    constraint fk_game_score_config foreign key (game_code) references game_config(game_code),
    index idx_game_score_ranking (game_code, score, duration_seconds),
    index idx_game_score_user (user_id, game_code)
);

create table if not exists interaction_notification (
    id bigint primary key auto_increment,
    recipient_user_id bigint not null,
    actor_user_id bigint null,
    event_type varchar(32) not null,
    source_type varchar(16) not null,
    source_id bigint not null,
    source_title varchar(255) not null default '',
    comment_id bigint not null default 0,
    content text not null,
    read_status boolean not null default false,
    create_time timestamp not null,
    constraint fk_notification_recipient foreign key (recipient_user_id) references app_user(id),
    constraint fk_notification_actor foreign key (actor_user_id) references app_user(id),
    unique key uk_notification_event (recipient_user_id, actor_user_id, event_type, source_type, source_id, comment_id),
    index idx_notification_inbox (recipient_user_id, read_status, create_time)
);

create table if not exists shop_order_notice_task (
    id bigint primary key auto_increment,
    order_id bigint not null unique,
    recipient varchar(255) not null,
    subject varchar(255) not null,
    content text not null,
    status varchar(16) not null default 'PENDING',
    attempts int not null default 0,
    next_attempt_at timestamp not null,
    last_error varchar(500) null,
    create_time timestamp not null,
    update_time timestamp not null,
    index idx_shop_notice_pending (status, next_attempt_at)
);

create table if not exists membership_plan (
    id bigint primary key auto_increment,
    plan_code varchar(32) not null,
    display_name varchar(64) not null,
    description varchar(255) not null default '',
    duration_days int not null,
    entitlements text not null,
    enabled boolean not null default true,
    sort_order int not null default 0,
    create_time timestamp not null,
    update_time timestamp not null,
    unique key uk_membership_plan_code (plan_code)
);

create table if not exists user_membership (
    id bigint primary key auto_increment,
    user_id bigint not null,
    plan_id bigint not null,
    start_time timestamp not null,
    end_time timestamp not null,
    status varchar(16) not null default 'ACTIVE',
    source varchar(32) not null default 'ADMIN',
    create_time timestamp not null,
    update_time timestamp not null,
    constraint fk_user_membership_user foreign key (user_id) references app_user(id),
    constraint fk_user_membership_plan foreign key (plan_id) references membership_plan(id),
    index idx_user_membership_active (user_id, status, end_time)
);

insert into membership_plan (plan_code, display_name, description, duration_days, entitlements, enabled, sort_order, create_time, update_time)
select 'COMPANION_MONTHLY', '陪伴会员', '解锁进阶宠物互动、会员音乐与专属身份标识', 30,
       '["PET_ADVANCED","MUSIC_PREMIUM","PROFILE_BADGE"]', true, 10, current_timestamp, current_timestamp
where not exists (select 1 from membership_plan where plan_code = 'COMPANION_MONTHLY');
