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

create table if not exists user_session (
    id bigint primary key auto_increment,
    access_token varchar(128) not null unique,
    user_id bigint not null,
    expires_at timestamp not null,
    create_time timestamp not null,
    constraint fk_user_session_user foreign key (user_id) references app_user(id)
);
