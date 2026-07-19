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
