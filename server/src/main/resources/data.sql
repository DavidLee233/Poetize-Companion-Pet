insert into article_sort (id, sort_name, sort_description, sort_type, priority)
select 1, '开发日志', '开发相关文章与系统记录', 0, 1
where not exists (select 1 from article_sort where id = 1);

insert into article_sort (id, sort_name, sort_description, sort_type, priority)
select 2, '生活记录', '日常记录与陪伴内容', 0, 2
where not exists (select 1 from article_sort where id = 2);

insert into article_label (id, sort_id, label_name, label_description)
select 1, 1, 'Spring Boot', '后端开发'
where not exists (select 1 from article_label where id = 1);

insert into article_label (id, sort_id, label_name, label_description)
select 2, 1, 'Vue3', '前端开发'
where not exists (select 1 from article_label where id = 2);

insert into article_label (id, sort_id, label_name, label_description)
select 3, 2, '日常', '陪伴生活'
where not exists (select 1 from article_label where id = 3);

insert into app_user (
    id, username, password_hash, email, phone_number, user_status, gender, avatar,
    introduction, user_type, user_level, create_time, update_time
)
select
    1,
    'admin',
    '$2a$10$gI0XUAnM0yvjNb8dkUB5A.7N0eZZF9RnBbTK.jZBOqVakiobP6KyK',
    'admin@example.com',
    '13800000000',
    true,
    0,
    'https://api.dicebear.com/9.x/thumbs/svg?seed=admin',
    '系统初始化管理员',
    0,
    10,
    current_timestamp,
    current_timestamp
where not exists (select 1 from app_user where id = 1);
