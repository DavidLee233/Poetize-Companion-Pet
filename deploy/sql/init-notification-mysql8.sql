SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `interaction_notification` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `recipient_user_id` bigint NOT NULL,
  `actor_user_id` bigint NOT NULL,
  `event_type` varchar(32) NOT NULL,
  `source_type` varchar(16) NOT NULL,
  `source_id` bigint NOT NULL,
  `source_title` varchar(255) NOT NULL DEFAULT '',
  `comment_id` bigint NOT NULL DEFAULT 0,
  `content` text NOT NULL,
  `read_status` tinyint(1) NOT NULL DEFAULT 0,
  `create_time` timestamp NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_notification_event` (`recipient_user_id`,`actor_user_id`,`event_type`,`source_type`,`source_id`,`comment_id`),
  KEY `idx_notification_inbox` (`recipient_user_id`,`read_status`,`create_time`),
  CONSTRAINT `fk_notification_recipient` FOREIGN KEY (`recipient_user_id`) REFERENCES `app_user` (`id`),
  CONSTRAINT `fk_notification_actor` FOREIGN KEY (`actor_user_id`) REFERENCES `app_user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
