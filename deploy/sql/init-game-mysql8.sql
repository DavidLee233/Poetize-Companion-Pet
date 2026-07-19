SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `game_config` (
  `game_code` varchar(32) NOT NULL,
  `display_name` varchar(64) NOT NULL,
  `description` varchar(255) NOT NULL DEFAULT '',
  `enabled` tinyint(1) NOT NULL DEFAULT 1,
  `gravity` int NOT NULL DEFAULT 42,
  `jump_strength` int NOT NULL DEFAULT 64,
  `obstacle_speed` int NOT NULL DEFAULT 3,
  `gap_size` int NOT NULL DEFAULT 168,
  PRIMARY KEY (`game_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO `game_config`
  (`game_code`, `display_name`, `description`, `enabled`, `gravity`, `jump_strength`, `obstacle_speed`, `gap_size`)
VALUES
  ('FLAPPY', '云端飞行', '点击或按空格帮助小伙伴穿过云柱。', 1, 42, 64, 3, 168),
  ('MEMORY', '记忆翻牌', '翻开卡片找到全部相同伙伴，步数越少越好。', 1, 40, 80, 6, 160),
  ('REACTION', '反应挑战', '等待信号亮起后立刻点击，测试你的反应速度。', 1, 35, 80, 3, 180),
  ('WHACK', '森林打地鼠', '在倒计时结束前找到不断冒头的小动物。', 1, 30, 80, 4, 180),
  ('CATCH', '接住星星', '移动小篮子接住从夜空落下的星星。', 1, 34, 80, 4, 180)
ON DUPLICATE KEY UPDATE `game_code` = VALUES(`game_code`);

-- 将早期默认的过高跳跃力度迁移为更平缓的数值；管理员自定义过的其他数值不覆盖。
UPDATE `game_config`
SET `jump_strength` = 64
WHERE `game_code` = 'FLAPPY' AND `jump_strength` = 92;

CREATE TABLE IF NOT EXISTS `game_score` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `game_code` varchar(32) NOT NULL,
  `score` int NOT NULL DEFAULT 0,
  `duration_seconds` int NOT NULL,
  `create_time` timestamp NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_game_score_ranking` (`game_code`, `score`, `duration_seconds`),
  KEY `idx_game_score_user` (`user_id`, `game_code`),
  CONSTRAINT `fk_game_score_user` FOREIGN KEY (`user_id`) REFERENCES `app_user` (`id`),
  CONSTRAINT `fk_game_score_config` FOREIGN KEY (`game_code`) REFERENCES `game_config` (`game_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 每位用户在每款游戏只保留排名最好的三条；同分时用时更短、提交更早的成绩优先。
DELETE s FROM `game_score` s
INNER JOIN (
  SELECT `id` FROM (
    SELECT `id`, ROW_NUMBER() OVER (
      PARTITION BY `user_id`,`game_code`
      ORDER BY `score` DESC,`duration_seconds` ASC,`create_time` ASC,`id` ASC
    ) AS rn
    FROM `game_score`
  ) ranked
  WHERE ranked.rn > 3
) expired ON expired.`id` = s.`id`;
