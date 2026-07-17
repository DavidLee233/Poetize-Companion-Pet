SET NAMES utf8mb4;

START TRANSACTION;

DELETE clr
FROM comment_like_record clr
JOIN article_comment ac ON ac.id = clr.comment_id
WHERE ac.source = 163
  AND ac.type = 'ARTICLE';

DELETE FROM article_comment
WHERE source = 163
  AND type = 'ARTICLE';

DELETE FROM article_like_record
WHERE article_id = 163;

DELETE FROM article_reaction_record
WHERE article_id = 163;

INSERT INTO article_like_record (article_id, user_id, create_time)
VALUES
  (163, 2, '2026-07-16 20:10:00'),
  (163, 3, '2026-07-16 20:18:00'),
  (163, 4, '2026-07-16 20:26:00');

INSERT INTO article_reaction_record (article_id, user_id, reaction_type, create_time, update_time)
VALUES
  (163, 2, 'LOVE', '2026-07-16 20:11:00', '2026-07-16 20:11:00'),
  (163, 3, 'LAUGH', '2026-07-16 20:19:00', '2026-07-16 20:19:00'),
  (163, 4, 'WOW', '2026-07-16 20:27:00', '2026-07-16 20:27:00'),
  (163, 1, 'HUG', '2026-07-16 20:31:00', '2026-07-16 20:31:00');

INSERT INTO article_comment (
  source, parent_comment_id, type, user_id, parent_user_id, like_count,
  comment_content, comment_info, floor_comment_id, create_time
) VALUES (
  163, 0, 'ARTICLE', 2, NULL, 0,
  'This sorting note is very clear. The images and code snippets make it easy to review.', 'seed-root', NULL, '2026-07-16 20:40:00'
);
SET @root_comment_1 = LAST_INSERT_ID();

INSERT INTO article_comment (
  source, parent_comment_id, type, user_id, parent_user_id, like_count,
  comment_content, comment_info, floor_comment_id, create_time
) VALUES (
  163, @root_comment_1, 'ARTICLE', 3, 2, 0,
  'Same here. The merge sort and quick sort sections are especially easy to revisit.', 'seed-reply', @root_comment_1, '2026-07-16 20:43:00'
);
SET @reply_comment_1 = LAST_INSERT_ID();

INSERT INTO article_comment (
  source, parent_comment_id, type, user_id, parent_user_id, like_count,
  comment_content, comment_info, floor_comment_id, create_time
) VALUES (
  163, @root_comment_1, 'ARTICLE', 4, 3, 0,
  'I am going to type all ten algorithms by hand and add a time complexity comparison table.', 'seed-reply', @root_comment_1, '2026-07-16 20:46:00'
);
SET @reply_comment_2 = LAST_INSERT_ID();

INSERT INTO article_comment (
  source, parent_comment_id, type, user_id, parent_user_id, like_count,
  comment_content, comment_info, floor_comment_id, create_time
) VALUES (
  163, 0, 'ARTICLE', 1, NULL, 0,
  'This kind of article can grow into a full topic page later, with memory tricks and interview notes.', 'seed-root', NULL, '2026-07-16 20:55:00'
);
SET @root_comment_2 = LAST_INSERT_ID();

INSERT INTO article_comment (
  source, parent_comment_id, type, user_id, parent_user_id, like_count,
  comment_content, comment_info, floor_comment_id, create_time
) VALUES (
  163, @root_comment_2, 'ARTICLE', 2, 1, 0,
  'Agreed. That would help both the reading experience on the site and future content operations.', 'seed-reply', @root_comment_2, '2026-07-16 21:01:00'
);
SET @reply_comment_3 = LAST_INSERT_ID();

INSERT INTO article_comment (
  source, parent_comment_id, type, user_id, parent_user_id, like_count,
  comment_content, comment_info, floor_comment_id, create_time
) VALUES (
  163, 0, 'ARTICLE', 3, NULL, 0,
  'I already tried the reactions here. Once the pet module joins in, this page will feel even more complete.', 'seed-root', NULL, '2026-07-16 21:08:00'
);
SET @root_comment_3 = LAST_INSERT_ID();

INSERT INTO comment_like_record (comment_id, user_id, create_time)
VALUES
  (@root_comment_1, 1, '2026-07-16 21:10:00'),
  (@root_comment_1, 4, '2026-07-16 21:11:00'),
  (@reply_comment_1, 2, '2026-07-16 21:12:00'),
  (@root_comment_2, 3, '2026-07-16 21:13:00'),
  (@reply_comment_3, 4, '2026-07-16 21:14:00'),
  (@root_comment_3, 2, '2026-07-16 21:15:00');

UPDATE article_comment ac
LEFT JOIN (
  SELECT comment_id, COUNT(*) AS like_count
  FROM comment_like_record
  GROUP BY comment_id
) clr ON clr.comment_id = ac.id
SET ac.like_count = COALESCE(clr.like_count, 0)
WHERE ac.source = 163
  AND ac.type = 'ARTICLE';

UPDATE blog_article
SET like_count = (
  SELECT COUNT(*) FROM article_like_record WHERE article_id = 163
)
WHERE id = 163;

COMMIT;
