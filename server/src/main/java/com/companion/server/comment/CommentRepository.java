package com.companion.server.comment;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class CommentRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public CommentRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Long insert(Long userId, SaveCommentRequest request) {
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        LocalDateTime now = LocalDateTime.now();
        jdbcTemplate.update(
                """
                insert into article_comment (
                  source, parent_comment_id, type, user_id, parent_user_id, like_count,
                  comment_content, comment_info, floor_comment_id, create_time
                ) values (
                  :source, :parentCommentId, :type, :userId, :parentUserId, 0,
                  :commentContent, :commentInfo, :floorCommentId, :createTime
                )
                """,
                new MapSqlParameterSource()
                        .addValue("source", request.source())
                        .addValue("parentCommentId", request.parentCommentId() == null ? 0L : request.parentCommentId())
                        .addValue("type", request.type())
                        .addValue("userId", userId)
                        .addValue("parentUserId", request.parentUserId())
                        .addValue("commentContent", request.commentContent())
                        .addValue("commentInfo", request.commentInfo())
                        .addValue("floorCommentId", request.floorCommentId())
                        .addValue("createTime", now),
                keyHolder,
                new String[]{"id"});
        return keyHolder.getKey().longValue();
    }

    public List<Long> findDescendantIds(Long commentId) {
        return jdbcTemplate.queryForList(
                """
                with recursive comment_tree as (
                  select id from article_comment where id = :id
                  union all
                  select child.id from article_comment child
                  inner join comment_tree parent on child.parent_comment_id = parent.id
                )
                select id from comment_tree
                """,
                new MapSqlParameterSource("id", commentId),
                Long.class);
    }

    public void deleteLikes(List<Long> commentIds) {
        if (commentIds.isEmpty()) return;
        jdbcTemplate.update("delete from comment_like_record where comment_id in (:ids)",
                new MapSqlParameterSource("ids", commentIds));
    }

    public int deleteAll(List<Long> commentIds) {
        if (commentIds.isEmpty()) return 0;
        return jdbcTemplate.update("delete from article_comment where id in (:ids)",
                new MapSqlParameterSource("ids", commentIds));
    }

    public Optional<CommentRow> findById(Long commentId) {
        return jdbcTemplate.query(
                        "select * from article_comment where id = :id",
                        new MapSqlParameterSource("id", commentId),
                        CommentRepository::mapRow)
                .stream()
                .findFirst();
    }

    public int countBySource(Long source, String type) {
        Integer count = jdbcTemplate.queryForObject(
                "select count(1) from article_comment where source = :source and type = :type",
                new MapSqlParameterSource()
                        .addValue("source", source)
                        .addValue("type", type),
                Integer.class);
        return count == null ? 0 : count;
    }

    public void deleteBySource(Long source, String type) {
        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("source", source)
                .addValue("type", type);
        jdbcTemplate.update(
                """
                delete from comment_like_record
                where comment_id in (
                  select id from article_comment where source = :source and type = :type
                )
                """,
                parameters);
        jdbcTemplate.update(
                "delete from article_comment where source = :source and type = :type",
                parameters);
    }

    public List<CommentRow> listRootComments(Long source, String type, int limit, int offset) {
        return jdbcTemplate.query(
                """
                select * from article_comment
                where source = :source and type = :type and parent_comment_id = 0
                order by create_time desc
                limit :limit offset :offset
                """,
                new MapSqlParameterSource()
                        .addValue("source", source)
                        .addValue("type", type)
                        .addValue("limit", limit)
                        .addValue("offset", offset),
                CommentRepository::mapRow);
    }

    public long countRootComments(Long source, String type) {
        Long count = jdbcTemplate.queryForObject(
                """
                select count(1) from article_comment
                where source = :source and type = :type and parent_comment_id = 0
                """,
                new MapSqlParameterSource()
                        .addValue("source", source)
                        .addValue("type", type),
                Long.class);
        return count == null ? 0 : count;
    }

    public List<CommentRow> listChildComments(Long source, String type, Long floorCommentId) {
        return jdbcTemplate.query(
                """
                select * from article_comment
                where source = :source and type = :type and floor_comment_id = :floorCommentId
                order by create_time asc
                """,
                new MapSqlParameterSource()
                        .addValue("source", source)
                        .addValue("type", type)
                        .addValue("floorCommentId", floorCommentId),
                CommentRepository::mapRow);
    }

    private static CommentRow mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new CommentRow(
                rs.getLong("id"),
                rs.getLong("source"),
                rs.getLong("parent_comment_id"),
                rs.getString("type"),
                rs.getLong("user_id"),
                rs.getObject("parent_user_id") == null ? null : rs.getLong("parent_user_id"),
                rs.getInt("like_count"),
                rs.getString("comment_content"),
                rs.getString("comment_info"),
                rs.getObject("floor_comment_id") == null ? null : rs.getLong("floor_comment_id"),
                rs.getTimestamp("create_time").toLocalDateTime());
    }

    public record CommentRow(
            Long id,
            Long source,
            Long parentCommentId,
            String type,
            Long userId,
            Long parentUserId,
            Integer likeCount,
            String commentContent,
            String commentInfo,
            Long floorCommentId,
            LocalDateTime createTime
    ) {
    }
}
