package com.companion.server.admin;

import com.companion.server.common.PageRequest;
import com.companion.server.common.PageResponse;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

@Repository
public class AdminCommentRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public AdminCommentRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public PageResponse<AdminCommentView> list(AdminCommentQuery query, boolean bossMode, Long currentUserId) {
        PageRequest pageRequest = new PageRequest(query.page(), query.size());
        StringBuilder where = new StringBuilder(" where 1=1 ");
        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("limit", pageRequest.normalizedSize())
                .addValue("offset", pageRequest.offset());

        if (!bossMode) {
            where.append(" and a.user_id = :currentUserId");
            parameters.addValue("currentUserId", currentUserId);
        }
        if (query.source() != null) {
            where.append(" and c.source = :source");
            parameters.addValue("source", query.source());
        }
        if (StringUtils.hasText(query.commentType())) {
            where.append(" and c.type = :commentType");
            parameters.addValue("commentType", query.commentType().trim().toUpperCase());
        }

        String fromClause = """
                from article_comment c
                left join blog_article a on a.id = c.source
                left join app_user u on u.id = c.user_id
                left join app_user pu on pu.id = c.parent_user_id
                """;

        Long total = jdbcTemplate.queryForObject(
                "select count(1) " + fromClause + where,
                parameters,
                Long.class);

        List<AdminCommentView> records = jdbcTemplate.query(
                """
                select c.id, c.source, a.article_title as source_title, c.type, c.user_id, u.username,
                       c.parent_user_id, pu.username as parent_username, c.comment_content, c.comment_info,
                       c.floor_comment_id, c.create_time
                """ + fromClause + where + " order by c.create_time desc limit :limit offset :offset",
                parameters,
                AdminCommentRepository::mapComment);

        return new PageResponse<>(pageRequest.normalizedPage(), pageRequest.normalizedSize(), total == null ? 0 : total, records);
    }

    public int delete(Long commentId, boolean bossMode, Long currentUserId) {
        if (bossMode) {
            MapSqlParameterSource parameters = new MapSqlParameterSource("id", commentId);
            jdbcTemplate.update(
                    """
                    delete from comment_like_record
                    where comment_id in (
                        select id from article_comment
                        where id = :id or floor_comment_id = :id or parent_comment_id = :id
                    )
                    """,
                    parameters);
            return jdbcTemplate.update(
                    """
                    delete from article_comment
                    where id = :id or floor_comment_id = :id or parent_comment_id = :id
                    """,
                    parameters);
        }
        return jdbcTemplate.update(
                """
                delete c from article_comment c
                inner join blog_article a on a.id = c.source
                where c.id = :id and a.user_id = :currentUserId
                """,
                new MapSqlParameterSource()
                        .addValue("id", commentId)
                        .addValue("currentUserId", currentUserId));
    }

    private static AdminCommentView mapComment(ResultSet rs, int rowNum) throws SQLException {
        return new AdminCommentView(
                rs.getLong("id"),
                rs.getLong("source"),
                rs.getString("source_title"),
                rs.getString("type"),
                rs.getLong("user_id"),
                rs.getString("username"),
                rs.getObject("parent_user_id") == null ? null : rs.getLong("parent_user_id"),
                rs.getString("parent_username"),
                rs.getString("comment_content"),
                rs.getString("comment_info"),
                rs.getObject("floor_comment_id") == null ? null : rs.getLong("floor_comment_id"),
                rs.getTimestamp("create_time").toLocalDateTime());
    }
}
