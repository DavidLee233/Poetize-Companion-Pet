SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `pet_species_config` (
  `species_code` varchar(32) NOT NULL,
  `display_name` varchar(64) NOT NULL,
  `description` varchar(255) NOT NULL DEFAULT '',
  `enabled` tinyint(1) NOT NULL DEFAULT 1,
  `sort_order` int NOT NULL DEFAULT 0,
  `unlock_tier` varchar(16) NOT NULL DEFAULT 'BASIC',
  `required_score` int NOT NULL DEFAULT 0,
  `membership_only` tinyint(1) NOT NULL DEFAULT 0,
  PRIMARY KEY (`species_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO `pet_species_config` (`species_code`,`display_name`,`description`,`enabled`,`sort_order`,`unlock_tier`,`required_score`,`membership_only`) VALUES
  ('CAT','橘子猫','有点贪睡但很亲人的基础伙伴',1,10,'BASIC',0,0),
  ('BUNNY','垂耳兔','胆小温柔、会认真听你说话',1,20,'INTERMEDIATE',250,0),
  ('FOX','小赤狐','机灵活泼的森林来客',1,30,'INTERMEDIATE',600,0),
  ('SLIME','云朵团子','软乎乎的奇妙生物',1,40,'ADVANCED',1200,0),
  ('OWL','星夜猫头鹰','安静睿智的夜空守望者',1,50,'ADVANCED',2000,0),
  ('DRAGON','翡翠幼龙','勇敢又爱收藏亮晶晶宝物的小龙',1,60,'ADVANCED',3200,0),
  ('PHOENIX','曜金凤凰','披着晨曦火焰的尊贵伙伴',1,70,'PREMIUM',0,1),
  ('UNICORN','月光独角兽','只在月色中显露星辉的梦幻伙伴',1,80,'PREMIUM',0,1),
  ('CELESTIAL_KOI','星河锦鲤','从银河游来的最高阶幸运生灵',1,90,'PREMIUM',0,1)
ON DUPLICATE KEY UPDATE `display_name`=VALUES(`display_name`),`description`=VALUES(`description`),`sort_order`=VALUES(`sort_order`),`unlock_tier`=VALUES(`unlock_tier`),`required_score`=VALUES(`required_score`),`membership_only`=VALUES(`membership_only`);

CREATE TABLE IF NOT EXISTS `companion_pet` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `pet_name` varchar(32) NOT NULL,
  `species_code` varchar(32) NOT NULL,
  `pet_level` int NOT NULL DEFAULT 1,
  `experience` int NOT NULL DEFAULT 0,
  `mood` int NOT NULL DEFAULT 80,
  `hunger` int NOT NULL DEFAULT 70,
  `energy` int NOT NULL DEFAULT 80,
  `last_daily_care_date` date DEFAULT NULL,
  `last_interaction_time` timestamp NULL DEFAULT NULL,
  `create_time` timestamp NOT NULL,
  `update_time` timestamp NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_companion_pet_user` (`user_id`),
  KEY `idx_companion_pet_species` (`species_code`),
  CONSTRAINT `fk_companion_pet_user` FOREIGN KEY (`user_id`) REFERENCES `app_user` (`id`),
  CONSTRAINT `fk_companion_pet_species` FOREIGN KEY (`species_code`) REFERENCES `pet_species_config` (`species_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `user_pet_unlock` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `species_code` varchar(32) NOT NULL,
  `unlock_source` varchar(24) NOT NULL,
  `score_snapshot` int NOT NULL DEFAULT 0,
  `create_time` timestamp NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pet_unlock_user_species` (`user_id`,`species_code`),
  KEY `idx_pet_unlock_species` (`species_code`),
  CONSTRAINT `fk_pet_unlock_user` FOREIGN KEY (`user_id`) REFERENCES `app_user` (`id`),
  CONSTRAINT `fk_pet_unlock_species` FOREIGN KEY (`species_code`) REFERENCES `pet_species_config` (`species_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT IGNORE INTO `user_pet_unlock` (`user_id`,`species_code`,`unlock_source`,`score_snapshot`,`create_time`)
SELECT p.`user_id`,p.`species_code`,'LEGACY',0,NOW()
FROM `companion_pet` p
INNER JOIN `pet_species_config` s ON s.`species_code`=p.`species_code`
WHERE p.`species_code`<>'CAT' AND s.`membership_only`=0;
