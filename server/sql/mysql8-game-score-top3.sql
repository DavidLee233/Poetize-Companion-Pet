SET NAMES utf8mb4;

-- 一次性清理旧数据：每位用户、每款游戏分别保留最好的三条成绩。
-- 排名规则与线上提交一致：分数更高优先；同分时用时更短、提交更早、ID 更小者优先。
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
