CREATE TABLE IF NOT EXISTS `membership_plan` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `plan_code` varchar(32) NOT NULL,
  `display_name` varchar(64) NOT NULL,
  `description` varchar(255) NOT NULL DEFAULT '',
  `duration_days` int NOT NULL,
  `entitlements` text NOT NULL,
  `enabled` tinyint(1) NOT NULL DEFAULT 1,
  `sort_order` int NOT NULL DEFAULT 0,
  `create_time` timestamp NOT NULL,
  `update_time` timestamp NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_membership_plan_code` (`plan_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `user_membership` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `plan_id` bigint NOT NULL,
  `start_time` timestamp NOT NULL,
  `end_time` timestamp NOT NULL,
  `status` varchar(16) NOT NULL DEFAULT 'ACTIVE',
  `source` varchar(32) NOT NULL DEFAULT 'ADMIN',
  `create_time` timestamp NOT NULL,
  `update_time` timestamp NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_user_membership_active` (`user_id`,`status`,`end_time`),
  CONSTRAINT `fk_user_membership_user` FOREIGN KEY (`user_id`) REFERENCES `app_user` (`id`),
  CONSTRAINT `fk_user_membership_plan` FOREIGN KEY (`plan_id`) REFERENCES `membership_plan` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO `membership_plan` (`plan_code`,`display_name`,`description`,`duration_days`,`entitlements`,`enabled`,`sort_order`,`create_time`,`update_time`)
SELECT 'COMPANION_MONTHLY','陪伴会员','解锁进阶宠物互动、会员音乐与专属身份标识',30,
       '["PET_ADVANCED","MUSIC_PREMIUM","PROFILE_BADGE"]',1,10,NOW(),NOW()
WHERE NOT EXISTS (SELECT 1 FROM `membership_plan` WHERE `plan_code`='COMPANION_MONTHLY');
