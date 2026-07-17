SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

CREATE DATABASE IF NOT EXISTS `companion`
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE `companion`;

DELETE FROM `user_session`;
DELETE FROM `verification_code`;
DELETE FROM `article_comment`;
DELETE FROM `blog_article`;
DELETE FROM `article_label`;
DELETE FROM `article_sort`;
DELETE FROM `app_user`;

INSERT INTO `app_user` (
  `id`,
  `username`,
  `password_hash`,
  `phone_number`,
  `email`,
  `user_status`,
  `gender`,
  `avatar`,
  `introduction`,
  `user_type`,
  `user_level`,
  `create_time`,
  `update_time`
)
SELECT
  u.`id`,
  u.`username`,
  LOWER(TRIM(u.`password`)),
  NULLIF(TRIM(u.`phone_number`), ''),
  NULLIF(TRIM(u.`email`), ''),
  COALESCE(u.`user_status`, 1),
  COALESCE(u.`gender`, 0),
  NULLIF(TRIM(u.`avatar`), ''),
  LEFT(COALESCE(u.`introduction`, ''), 500),
  COALESCE(u.`user_type`, 2),
  CASE
    WHEN COALESCE(u.`user_type`, 2) = 0 THEN 10
    WHEN COALESCE(u.`user_type`, 2) = 1 THEN 6
    ELSE 1
  END,
  COALESCE(u.`create_time`, CURRENT_TIMESTAMP),
  COALESCE(u.`update_time`, COALESCE(u.`create_time`, CURRENT_TIMESTAMP))
FROM `poetize_legacy`.`user` u
WHERE u.`deleted` = 0;

INSERT INTO `article_sort` (
  `id`,
  `sort_name`,
  `sort_description`,
  `sort_type`,
  `priority`
)
SELECT
  s.`id`,
  s.`sort_name`,
  LEFT(COALESCE(s.`sort_description`, ''), 255),
  COALESCE(s.`sort_type`, 0),
  COALESCE(s.`priority`, 0)
FROM `poetize_legacy`.`sort` s;

INSERT INTO `article_label` (
  `id`,
  `sort_id`,
  `label_name`,
  `label_description`
)
SELECT
  l.`id`,
  l.`sort_id`,
  l.`label_name`,
  LEFT(COALESCE(l.`label_description`, ''), 255)
FROM `poetize_legacy`.`label` l
INNER JOIN `article_sort` s ON s.`id` = l.`sort_id`;

INSERT INTO `blog_article` (
  `id`,
  `user_id`,
  `sort_id`,
  `label_id`,
  `article_cover`,
  `article_title`,
  `article_content`,
  `video_url`,
  `view_value`,
  `tips`,
  `view_type`,
  `view_count`,
  `like_count`,
  `comment_status`,
  `recommend_status`,
  `create_time`,
  `update_time`
)
SELECT
  a.`id`,
  a.`user_id`,
  a.`sort_id`,
  a.`label_id`,
  NULLIF(TRIM(a.`article_cover`), ''),
  a.`article_title`,
  a.`article_content`,
  NULL,
  NULL,
  NULL,
  'PUBLIC',
  COALESCE(a.`view_count`, 0),
  COALESCE(a.`like_count`, 0),
  COALESCE(a.`comment_status`, 1),
  COALESCE(a.`recommend_status`, 0),
  COALESCE(a.`create_time`, CURRENT_TIMESTAMP),
  COALESCE(a.`update_time`, COALESCE(a.`create_time`, CURRENT_TIMESTAMP))
FROM `poetize_legacy`.`article` a
INNER JOIN `app_user` u ON u.`id` = a.`user_id`
INNER JOIN `article_sort` s ON s.`id` = a.`sort_id`
INNER JOIN `article_label` l ON l.`id` = a.`label_id`
WHERE a.`deleted` = 0;

INSERT INTO `article_comment` (
  `id`,
  `source`,
  `parent_comment_id`,
  `type`,
  `user_id`,
  `parent_user_id`,
  `like_count`,
  `comment_content`,
  `comment_info`,
  `floor_comment_id`,
  `create_time`
)
SELECT
  c.`id`,
  c.`source`,
  COALESCE(c.`parent_comment_id`, 0),
  'ARTICLE',
  c.`user_id`,
  c.`parent_user_id`,
  COALESCE(c.`like_count`, 0),
  c.`comment_content`,
  LEFT(COALESCE(c.`comment_info`, ''), 255),
  c.`floor_comment_id`,
  COALESCE(c.`create_time`, CURRENT_TIMESTAMP)
FROM `poetize_legacy`.`comment` c
INNER JOIN `blog_article` a ON a.`id` = c.`source`
INNER JOIN `app_user` u ON u.`id` = c.`user_id`
WHERE LOWER(c.`type`) = 'article';

SET @next_user_id = (SELECT COALESCE(MAX(`id`), 0) + 1 FROM `app_user`);
SET @next_sort_id = (SELECT COALESCE(MAX(`id`), 0) + 1 FROM `article_sort`);
SET @next_label_id = (SELECT COALESCE(MAX(`id`), 0) + 1 FROM `article_label`);
SET @next_article_id = (SELECT COALESCE(MAX(`id`), 0) + 1 FROM `blog_article`);
SET @next_comment_id = (SELECT COALESCE(MAX(`id`), 0) + 1 FROM `article_comment`);

SET @sql_user = CONCAT('ALTER TABLE `app_user` AUTO_INCREMENT = ', @next_user_id);
SET @sql_sort = CONCAT('ALTER TABLE `article_sort` AUTO_INCREMENT = ', @next_sort_id);
SET @sql_label = CONCAT('ALTER TABLE `article_label` AUTO_INCREMENT = ', @next_label_id);
SET @sql_article = CONCAT('ALTER TABLE `blog_article` AUTO_INCREMENT = ', @next_article_id);
SET @sql_comment = CONCAT('ALTER TABLE `article_comment` AUTO_INCREMENT = ', @next_comment_id);

PREPARE stmt_user FROM @sql_user;
EXECUTE stmt_user;
DEALLOCATE PREPARE stmt_user;

PREPARE stmt_sort FROM @sql_sort;
EXECUTE stmt_sort;
DEALLOCATE PREPARE stmt_sort;

PREPARE stmt_label FROM @sql_label;
EXECUTE stmt_label;
DEALLOCATE PREPARE stmt_label;

PREPARE stmt_article FROM @sql_article;
EXECUTE stmt_article;
DEALLOCATE PREPARE stmt_article;

PREPARE stmt_comment FROM @sql_comment;
EXECUTE stmt_comment;
DEALLOCATE PREPARE stmt_comment;

SET FOREIGN_KEY_CHECKS = 1;
