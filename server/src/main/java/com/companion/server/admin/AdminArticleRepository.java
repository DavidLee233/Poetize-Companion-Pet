package com.companion.server.admin;

import com.companion.server.article.ArticleSummary;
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
public class AdminArticleRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public AdminArticleRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public PageResponse<ArticleSummary> list(AdminArticleQuery query, boolean bossMode, Long currentUserId) {
        PageRequest pageRequest = new PageRequest(query.page(), query.size());
        StringBuilder where = new StringBuilder(" where 1=1 ");
        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("limit", pageRequest.normalizedSize())
                .addValue("offset", pageRequest.offset());
        if (!bossMode) {
            where.append(" and a.user_id = :currentUserId");
            parameters.addValue("currentUserId", currentUserId);
        } else if (query.userId() != null) {
            where.append(" and a.user_id = :userId");
            parameters.addValue("userId", query.userId());
        }
        if (query.sortId() != null) {
            where.append(" and a.sort_id = :sortId");
            parameters.addValue("sortId", query.sortId());
        }
        if (query.labelId() != null) {
            where.append(" and a.label_id = :labelId");
            parameters.addValue("labelId", query.labelId());
        }
        if (query.recommendStatus() != null) {
            where.append(" and a.recommend_status = :recommendStatus");
            parameters.addValue("recommendStatus", query.recommendStatus());
        }
        if (StringUtils.hasText(query.viewType())) {
            where.append(" and a.view_type = :viewType");
            parameters.addValue("viewType", query.viewType().trim().toUpperCase());
        }
        if (StringUtils.hasText(query.search())) {
            where.append(" and a.article_title like :keyword");
            parameters.addValue("keyword", "%" + query.search().trim() + "%");
        }
        Long total = jdbcTemplate.queryForObject("select count(1) from blog_article a " + where, parameters, Long.class);
        List<ArticleSummary> records = jdbcTemplate.query(
                """
                select a.id, a.user_id, u.username, a.sort_id, s.sort_name, a.label_id, l.label_name,
                       a.article_cover, a.article_title, a.article_content, a.comment_status, a.recommend_status,
                       a.view_count, a.video_url, a.create_time,
                       (select count(1) from article_comment c where c.source = a.id and c.type = 'ARTICLE') as comment_count
                from blog_article a
                left join app_user u on u.id = a.user_id
                left join article_sort s on s.id = a.sort_id
                left join article_label l on l.id = a.label_id
                """ + where + " order by a.create_time desc limit :limit offset :offset",
                parameters,
                AdminArticleRepository::mapSummary);
        return new PageResponse<>(pageRequest.normalizedPage(), pageRequest.normalizedSize(), total == null ? 0 : total, records);
    }

    public void updateArticleStatus(Long articleId, Long userId, boolean bossMode, UpdateArticleStatusRequest request) {
        String sql = bossMode
                ? """
                  update blog_article
                  set comment_status = coalesce(:commentStatus, comment_status),
                      recommend_status = coalesce(:recommendStatus, recommend_status),
                      update_time = current_timestamp
                  where id = :articleId
                  """
                : """
                  update blog_article
                  set comment_status = coalesce(:commentStatus, comment_status),
                      recommend_status = coalesce(:recommendStatus, recommend_status),
                      update_time = current_timestamp
                  where id = :articleId and user_id = :userId
                  """;
        jdbcTemplate.update(
                sql,
                new MapSqlParameterSource()
                        .addValue("articleId", articleId)
                        .addValue("userId", userId)
                        .addValue("commentStatus", request.commentStatus())
                        .addValue("recommendStatus", request.recommendStatus()));
    }

    private static ArticleSummary mapSummary(ResultSet rs, int rowNum) throws SQLException {
        String content = rs.getString("article_content");
        if (content != null && content.length() > 180) {
            content = content.substring(0, 180);
        }
        return new ArticleSummary(
                rs.getLong("id"),
                rs.getLong("user_id"),
                rs.getString("username"),
                rs.getLong("sort_id"),
                rs.getString("sort_name"),
                rs.getLong("label_id"),
                rs.getString("label_name"),
                rs.getString("article_cover"),
                rs.getString("article_title"),
                content,
                rs.getBoolean("comment_status"),
                rs.getBoolean("recommend_status"),
                rs.getInt("view_count"),
                rs.getInt("comment_count"),
                StringUtils.hasText(rs.getString("video_url")),
                rs.getTimestamp("create_time").toLocalDateTime());
    }
}
