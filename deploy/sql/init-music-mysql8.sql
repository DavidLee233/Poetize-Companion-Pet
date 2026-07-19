SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `music_track` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `title` varchar(128) NOT NULL,
  `artist` varchar(128) NOT NULL,
  `album` varchar(128) NOT NULL DEFAULT '',
  `audio_url` varchar(500) NOT NULL,
  `cover_url` varchar(500) DEFAULT NULL,
  `lyrics` text NOT NULL,
  `duration_seconds` int DEFAULT NULL,
  `sort_order` int NOT NULL DEFAULT 0,
  `enabled` tinyint(1) NOT NULL DEFAULT 1,
  `file_size` bigint NOT NULL DEFAULT 0,
  `create_time` timestamp NOT NULL,
  `update_time` timestamp NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_music_track_enabled_sort` (`enabled`, `sort_order`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

SET @lyrics_column_exists = (
  SELECT COUNT(*)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'music_track'
    AND COLUMN_NAME = 'lyrics'
);
SET @lyrics_migration_sql = IF(
  @lyrics_column_exists = 0,
  'ALTER TABLE `music_track` ADD COLUMN `lyrics` text NOT NULL AFTER `cover_url`',
  'SELECT 1'
);
PREPARE lyrics_migration FROM @lyrics_migration_sql;
EXECUTE lyrics_migration;
DEALLOCATE PREPARE lyrics_migration;
