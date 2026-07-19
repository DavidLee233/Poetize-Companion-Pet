package com.companion.server.engagement;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class InteractionRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public InteractionRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public ToggleLikeResponse toggleArticleLike(Long articleId, Long userId) {
        boolean liked = toggleUniqueRecord("article_like_record", "article_id", articleId, userId);
        int count = countArticleLikes(articleId);
        syncArticleLikeCount(articleId, count);
        return new ToggleLikeResponse(liked, count);
    }

    public ToggleLikeResponse togglePhotoLike(Long photoId, Long userId) {
        boolean liked = toggleUniqueRecord("photo_like_record", "photo_id", photoId, userId);
        int count = countPhotoLikes(photoId);
        return new ToggleLikeResponse(liked, count);
    }

    public ToggleLikeResponse toggleCommentLike(Long commentId, Long userId) {
        boolean liked = toggleUniqueRecord("comment_like_record", "comment_id", commentId, userId);
        int count = countCommentLikes(commentId);
        syncCommentLikeCount(commentId, count);
        return new ToggleLikeResponse(liked, count);
    }

    public boolean hasArticleLike(Long articleId, Long userId) {
        if (userId == null) {
            return false;
        }
        return hasUniqueRecord("article_like_record", "article_id", articleId, userId);
    }

    public boolean hasCommentLike(Long commentId, Long userId) {
        if (userId == null) {
            return false;
        }
        return hasUniqueRecord("comment_like_record", "comment_id", commentId, userId);
    }

    public boolean hasPhotoLike(Long photoId, Long userId) {
        if (userId == null) {
            return false;
        }
        return hasUniqueRecord("photo_like_record", "photo_id", photoId, userId);
    }

    public List<ArticleReactionSummary> listArticleReactionSummary(Long articleId, Long userId) {
        Set<String> mine = new HashSet<>(listCurrentUserReactionTypes(articleId, userId));
        return jdbcTemplate.query(
                """
                select reaction_type, count(1) as reaction_count
                from article_reaction_record
                where article_id = :articleId
                group by reaction_type
                order by reaction_count desc, reaction_type asc
                """,
                new MapSqlParameterSource("articleId", articleId),
                (rs, rowNum) -> new ArticleReactionSummary(
                        rs.getString("reaction_type"),
                        rs.getInt("reaction_count"),
                        mine.contains(rs.getString("reaction_type"))));
    }

    public List<ArticleReactionSummary> toggleArticleReaction(Long articleId, Long userId, String reactionType) {
        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("articleId", articleId)
                .addValue("userId", userId)
                .addValue("reactionType", reactionType);
        int removed = jdbcTemplate.update(
                """
                delete from article_reaction_record
                where article_id = :articleId and user_id = :userId and reaction_type = :reactionType
                """,
                parameters);
        if (removed == 0) {
            LocalDateTime now = LocalDateTime.now();
            jdbcTemplate.update(
                    """
                    insert into article_reaction_record (article_id, user_id, reaction_type, create_time, update_time)
                    values (:articleId, :userId, :reactionType, :now, :now)
                    """,
                    parameters.addValue("now", now));
        }
        return listArticleReactionSummary(articleId, userId);
    }

    private boolean toggleUniqueRecord(String tableName, String targetColumn, Long targetId, Long userId) {
        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("targetId", targetId)
                .addValue("userId", userId);
        int removed = jdbcTemplate.update(
                "delete from " + tableName + " where " + targetColumn + " = :targetId and user_id = :userId",
                parameters);
        if (removed > 0) {
            return false;
        }
        jdbcTemplate.update(
                "insert into " + tableName + " (" + targetColumn + ", user_id, create_time) values (:targetId, :userId, :now)",
                parameters.addValue("now", LocalDateTime.now()));
        return true;
    }

    private boolean hasUniqueRecord(String tableName, String targetColumn, Long targetId, Long userId) {
        Integer count = jdbcTemplate.queryForObject(
                "select count(1) from " + tableName + " where " + targetColumn + " = :targetId and user_id = :userId",
                new MapSqlParameterSource()
                        .addValue("targetId", targetId)
                        .addValue("userId", userId),
                Integer.class);
        return count != null && count > 0;
    }

    private int countArticleLikes(Long articleId) {
        Integer count = jdbcTemplate.queryForObject(
                "select count(1) from article_like_record where article_id = :articleId",
                new MapSqlParameterSource("articleId", articleId),
                Integer.class);
        return count == null ? 0 : count;
    }

    public int countPhotoLikes(Long photoId) {
        Integer count = jdbcTemplate.queryForObject(
                "select count(1) from photo_like_record where photo_id = :photoId",
                new MapSqlParameterSource("photoId", photoId),
                Integer.class);
        return count == null ? 0 : count;
    }

    public void deletePhotoLikes(Long photoId) {
        jdbcTemplate.update(
                "delete from photo_like_record where photo_id = :photoId",
                new MapSqlParameterSource("photoId", photoId));
    }

    private int countCommentLikes(Long commentId) {
        Integer count = jdbcTemplate.queryForObject(
                "select count(1) from comment_like_record where comment_id = :commentId",
                new MapSqlParameterSource("commentId", commentId),
                Integer.class);
        return count == null ? 0 : count;
    }

    private void syncArticleLikeCount(Long articleId, int count) {
        jdbcTemplate.update(
                "update blog_article set like_count = :count where id = :id",
                new MapSqlParameterSource()
                        .addValue("count", count)
                        .addValue("id", articleId));
    }

    private void syncCommentLikeCount(Long commentId, int count) {
        jdbcTemplate.update(
                "update article_comment set like_count = :count where id = :id",
                new MapSqlParameterSource()
                        .addValue("count", count)
                        .addValue("id", commentId));
    }

    private List<String> listCurrentUserReactionTypes(Long articleId, Long userId) {
        if (userId == null) {
            return List.of();
        }
        return jdbcTemplate.query(
                """
                select reaction_type
                from article_reaction_record
                where article_id = :articleId and user_id = :userId
                """,
                new MapSqlParameterSource()
                        .addValue("articleId", articleId)
                        .addValue("userId", userId),
                (rs, rowNum) -> rs.getString("reaction_type"));
    }
}
