SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

CREATE DATABASE IF NOT EXISTS `companion`
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE `companion`;

DROP TABLE IF EXISTS `user_session`;
DROP TABLE IF EXISTS `verification_code`;
DROP TABLE IF EXISTS `article_comment`;
DROP TABLE IF EXISTS `blog_article`;
DROP TABLE IF EXISTS `article_label`;
DROP TABLE IF EXISTS `article_sort`;
DROP TABLE IF EXISTS `app_user`;

CREATE TABLE `app_user` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `username` varchar(64) NOT NULL,
  `password_hash` varchar(255) NOT NULL,
  `phone_number` varchar(32) DEFAULT NULL,
  `email` varchar(128) DEFAULT NULL,
  `user_status` tinyint(1) NOT NULL DEFAULT 1,
  `gender` int NOT NULL DEFAULT 0,
  `avatar` varchar(255) DEFAULT NULL,
  `introduction` varchar(500) NOT NULL DEFAULT '',
  `user_type` int NOT NULL DEFAULT 2,
  `user_level` int NOT NULL DEFAULT 1,
  `create_time` timestamp NOT NULL,
  `update_time` timestamp NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_app_user_username` (`username`),
  UNIQUE KEY `uk_app_user_phone_number` (`phone_number`),
  UNIQUE KEY `uk_app_user_email` (`email`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `article_sort` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `sort_name` varchar(64) NOT NULL,
  `sort_description` varchar(255) NOT NULL DEFAULT '',
  `sort_type` int NOT NULL DEFAULT 0,
  `priority` int NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `article_label` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `sort_id` bigint NOT NULL,
  `label_name` varchar(64) NOT NULL,
  `label_description` varchar(255) NOT NULL DEFAULT '',
  PRIMARY KEY (`id`),
  KEY `idx_article_label_sort_id` (`sort_id`),
  CONSTRAINT `fk_article_label_sort`
    FOREIGN KEY (`sort_id`) REFERENCES `article_sort` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `blog_article` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `sort_id` bigint NOT NULL,
  `label_id` bigint NOT NULL,
  `article_cover` varchar(255) DEFAULT NULL,
  `article_title` varchar(255) NOT NULL,
  `article_content` longtext NOT NULL,
  `video_url` varchar(255) DEFAULT NULL,
  `view_value` varchar(255) DEFAULT NULL,
  `tips` varchar(255) DEFAULT NULL,
  `view_type` varchar(32) NOT NULL DEFAULT 'PUBLIC',
  `view_count` int NOT NULL DEFAULT 0,
  `like_count` int NOT NULL DEFAULT 0,
  `comment_status` tinyint(1) NOT NULL DEFAULT 1,
  `recommend_status` tinyint(1) NOT NULL DEFAULT 0,
  `create_time` timestamp NOT NULL,
  `update_time` timestamp NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_blog_article_user_id` (`user_id`),
  KEY `idx_blog_article_sort_id` (`sort_id`),
  KEY `idx_blog_article_label_id` (`label_id`),
  CONSTRAINT `fk_blog_article_user`
    FOREIGN KEY (`user_id`) REFERENCES `app_user` (`id`),
  CONSTRAINT `fk_blog_article_sort`
    FOREIGN KEY (`sort_id`) REFERENCES `article_sort` (`id`),
  CONSTRAINT `fk_blog_article_label`
    FOREIGN KEY (`label_id`) REFERENCES `article_label` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `article_comment` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `source` bigint NOT NULL,
  `parent_comment_id` bigint NOT NULL DEFAULT 0,
  `type` varchar(32) NOT NULL,
  `user_id` bigint NOT NULL,
  `parent_user_id` bigint DEFAULT NULL,
  `like_count` int NOT NULL DEFAULT 0,
  `comment_content` text NOT NULL,
  `comment_info` varchar(255) DEFAULT NULL,
  `floor_comment_id` bigint DEFAULT NULL,
  `create_time` timestamp NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_article_comment_source_type` (`source`, `type`),
  KEY `idx_article_comment_user_id` (`user_id`),
  CONSTRAINT `fk_article_comment_user`
    FOREIGN KEY (`user_id`) REFERENCES `app_user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `verification_code` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `place` varchar(128) NOT NULL,
  `code_type` varchar(16) NOT NULL,
  `scene` varchar(32) NOT NULL,
  `code` varchar(16) NOT NULL,
  `used` tinyint(1) NOT NULL DEFAULT 0,
  `expires_at` timestamp NOT NULL,
  `create_time` timestamp NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `user_session` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `access_token` varchar(128) NOT NULL,
  `user_id` bigint NOT NULL,
  `expires_at` timestamp NOT NULL,
  `create_time` timestamp NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_session_access_token` (`access_token`),
  KEY `idx_user_session_user_id` (`user_id`),
  CONSTRAINT `fk_user_session_user`
    FOREIGN KEY (`user_id`) REFERENCES `app_user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

SET FOREIGN_KEY_CHECKS = 1;
