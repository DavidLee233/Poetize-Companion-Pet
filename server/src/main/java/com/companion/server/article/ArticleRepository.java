package com.companion.server.article;

import com.companion.server.common.PageRequest;
import com.companion.server.common.PageResponse;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

@Repository
public class ArticleRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public ArticleRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Long insert(Long userId, SaveArticleRequest request) {
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        LocalDateTime now = LocalDateTime.now();
        jdbcTemplate.update(
                """
                insert into blog_article (
                  user_id, sort_id, label_id, article_cover, article_title, article_content,
                  video_url, view_value, tips, view_type, view_count, like_count,
                  comment_status, recommend_status, create_time, update_time
                ) values (
                  :userId, :sortId, :labelId, :articleCover, :articleTitle, :articleContent,
                  :videoUrl, :viewValue, :tips, :viewType, 0, 0, :commentStatus, :recommendStatus, :now, :now
                )
                """,
                new MapSqlParameterSource()
                        .addValue("userId", userId)
                        .addValue("sortId", request.sortId())
                        .addValue("labelId", request.labelId())
                        .addValue("articleCover", request.articleCover())
                        .addValue("articleTitle", request.articleTitle())
                        .addValue("articleContent", request.articleContent())
                        .addValue("videoUrl", request.videoUrl())
                        .addValue("viewValue", request.viewValue())
                        .addValue("tips", request.tips())
                        .addValue("viewType", request.viewType())
                        .addValue("commentStatus", request.commentStatus())
                        .addValue("recommendStatus", request.recommendStatus())
                        .addValue("now", now),
                keyHolder,
                new String[]{"id"});
        return keyHolder.getKey().longValue();
    }

    public void update(Long articleId, Long userId, SaveArticleRequest request) {
        jdbcTemplate.update(
                """
                update blog_article
                set sort_id = :sortId,
                    label_id = :labelId,
                    article_cover = :articleCover,
                    article_title = :articleTitle,
                    article_content = :articleContent,
                    video_url = :videoUrl,
                    view_value = :viewValue,
                    tips = :tips,
                    view_type = :viewType,
                    comment_status = :commentStatus,
                    recommend_status = :recommendStatus,
                    update_time = :now
                where id = :id and user_id = :userId
                """,
                new MapSqlParameterSource()
                        .addValue("id", articleId)
                        .addValue("userId", userId)
                        .addValue("sortId", request.sortId())
                        .addValue("labelId", request.labelId())
                        .addValue("articleCover", request.articleCover())
                        .addValue("articleTitle", request.articleTitle())
                        .addValue("articleContent", request.articleContent())
                        .addValue("videoUrl", request.videoUrl())
                        .addValue("viewValue", request.viewValue())
                        .addValue("tips", request.tips())
                        .addValue("viewType", request.viewType())
                        .addValue("commentStatus", request.commentStatus())
                        .addValue("recommendStatus", request.recommendStatus())
                        .addValue("now", LocalDateTime.now()));
    }

    public int updateAsAdmin(Long articleId, SaveArticleRequest request) {
        return jdbcTemplate.update(
                """
                update blog_article
                set sort_id = :sortId,
                    label_id = :labelId,
                    article_cover = :articleCover,
                    article_title = :articleTitle,
                    article_content = :articleContent,
                    video_url = :videoUrl,
                    view_value = :viewValue,
                    tips = :tips,
                    view_type = :viewType,
                    comment_status = :commentStatus,
                    recommend_status = :recommendStatus,
                    update_time = :now
                where id = :id
                """,
                articleParameters(articleId, request));
    }

    public int deleteAsAdmin(Long articleId) {
        MapSqlParameterSource parameters = new MapSqlParameterSource("articleId", articleId);
        jdbcTemplate.update(
                "delete from comment_like_record where comment_id in "
                        + "(select id from article_comment where source = :articleId and type = 'ARTICLE')",
                parameters);
        jdbcTemplate.update(
                "delete from article_comment where source = :articleId and type = 'ARTICLE'",
                parameters);
        jdbcTemplate.update("delete from article_like_record where article_id = :articleId", parameters);
        jdbcTemplate.update("delete from article_reaction_record where article_id = :articleId", parameters);
        return jdbcTemplate.update("delete from blog_article where id = :articleId", parameters);
    }

    public int updateArticleStatus(Long articleId, Long userId, Boolean commentStatus, Boolean recommendStatus) {
        return jdbcTemplate.update(
                """
                update blog_article
                set comment_status = coalesce(:commentStatus, comment_status),
                    recommend_status = coalesce(:recommendStatus, recommend_status),
                    update_time = :now
                where id = :id and user_id = :userId
                """,
                new MapSqlParameterSource()
                        .addValue("id", articleId)
                        .addValue("userId", userId)
                        .addValue("commentStatus", commentStatus)
                        .addValue("recommendStatus", recommendStatus)
                        .addValue("now", LocalDateTime.now()));
    }

    public int delete(Long articleId, Long userId) {
        return jdbcTemplate.update(
                "delete from blog_article where id = :id and user_id = :userId",
                new MapSqlParameterSource()
                        .addValue("id", articleId)
                        .addValue("userId", userId));
    }

    private MapSqlParameterSource articleParameters(Long articleId, SaveArticleRequest request) {
        return new MapSqlParameterSource()
                .addValue("id", articleId)
                .addValue("sortId", request.sortId())
                .addValue("labelId", request.labelId())
                .addValue("articleCover", request.articleCover())
                .addValue("articleTitle", request.articleTitle())
                .addValue("articleContent", request.articleContent())
                .addValue("videoUrl", request.videoUrl())
                .addValue("viewValue", request.viewValue())
                .addValue("tips", request.tips())
                .addValue("viewType", request.viewType())
                .addValue("commentStatus", request.commentStatus())
                .addValue("recommendStatus", request.recommendStatus())
                .addValue("now", LocalDateTime.now());
    }

    public Optional<ArticleEntity> findById(Long articleId) {
        return jdbcTemplate.query(
                        "select * from blog_article where id = :id",
                        new MapSqlParameterSource("id", articleId),
                        ArticleRepository::mapEntity)
                .stream()
                .findFirst();
    }

    public Optional<ArticleDetail> findDetailById(Long articleId) {
        return jdbcTemplate.query(
                        """
                        select a.id, a.user_id, u.username, a.sort_id, s.sort_name, a.label_id, l.label_name,
                               a.article_cover, a.article_title, a.article_content, a.video_url, a.view_type, a.tips,
                               a.comment_status, a.recommend_status, a.view_count, a.like_count,
                               (select count(1) from article_comment c where c.source = a.id and c.type = 'ARTICLE') as comment_count,
                               a.create_time, a.update_time
                        from blog_article a
                        left join app_user u on u.id = a.user_id
                        left join article_sort s on s.id = a.sort_id
                        left join article_label l on l.id = a.label_id
                        where a.id = :id
                        """,
                        new MapSqlParameterSource("id", articleId),
                        ArticleRepository::mapDetail)
                .stream()
                .findFirst();
    }

    public void incrementViewCount(Long articleId) {
        jdbcTemplate.update(
                "update blog_article set view_count = view_count + 1 where id = :id",
                new MapSqlParameterSource("id", articleId));
    }

    public PageResponse<ArticleSummary> list(ArticleQuery query) {
        PageRequest pageRequest = new PageRequest(query.page(), query.size());
        StringBuilder where = new StringBuilder(" where 1=1 ");
        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("limit", pageRequest.normalizedSize())
                .addValue("offset", pageRequest.offset());

        if (query.sortId() != null) {
            where.append(" and a.sort_id = :sortId");
            parameters.addValue("sortId", query.sortId());
        }
        if (query.labelId() != null) {
            where.append(" and a.label_id = :labelId");
            parameters.addValue("labelId", query.labelId());
        }
        if (Boolean.TRUE.equals(query.recommendOnly())) {
            where.append(" and a.recommend_status = true");
        }
        if (StringUtils.hasText(query.search())) {
            where.append(" and (a.article_title like :keyword or a.article_content like :keyword or u.username like :keyword)");
            parameters.addValue("keyword", "%" + query.search().trim() + "%");
        }

        Long total = jdbcTemplate.queryForObject(
                "select count(1) from blog_article a left join app_user u on u.id = a.user_id " + where,
                parameters,
                Long.class);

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
                """
                        + where
                        + " order by a.create_time desc limit :limit offset :offset",
                parameters,
                ArticleRepository::mapSummary);

        return new PageResponse<>(pageRequest.normalizedPage(), pageRequest.normalizedSize(), total == null ? 0 : total, records);
    }

    public List<ArticleSummary> listBySort(Long sortId, int limit) {
        return jdbcTemplate.query(
                """
                select a.id, a.user_id, u.username, a.sort_id, s.sort_name, a.label_id, l.label_name,
                       a.article_cover, a.article_title, a.article_content, a.comment_status, a.recommend_status,
                       a.view_count, a.video_url, a.create_time,
                       (select count(1) from article_comment c where c.source = a.id and c.type = 'ARTICLE') as comment_count
                from blog_article a
                left join app_user u on u.id = a.user_id
                left join article_sort s on s.id = a.sort_id
                left join article_label l on l.id = a.label_id
                where a.sort_id = :sortId
                order by a.create_time desc
                limit :limit
                """,
                new MapSqlParameterSource()
                        .addValue("sortId", sortId)
                        .addValue("limit", limit),
                ArticleRepository::mapSummary);
    }

    public List<Long> findAllSortIds() {
        return jdbcTemplate.query(
                "select id from article_sort order by id",
                new MapSqlParameterSource(),
                (rs, rowNum) -> rs.getLong("id"));
    }

    private static ArticleEntity mapEntity(ResultSet rs, int rowNum) throws SQLException {
        return new ArticleEntity(
                rs.getLong("id"),
                rs.getLong("user_id"),
                rs.getLong("sort_id"),
                rs.getLong("label_id"),
                rs.getString("article_cover"),
                rs.getString("article_title"),
                rs.getString("article_content"),
                rs.getString("video_url"),
                rs.getString("view_value"),
                rs.getString("tips"),
                rs.getString("view_type"),
                rs.getInt("view_count"),
                rs.getInt("like_count"),
                rs.getBoolean("comment_status"),
                rs.getBoolean("recommend_status"),
                rs.getTimestamp("create_time").toLocalDateTime(),
                rs.getTimestamp("update_time").toLocalDateTime());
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

    private static ArticleDetail mapDetail(ResultSet rs, int rowNum) throws SQLException {
        return new ArticleDetail(
                rs.getLong("id"),
                rs.getLong("user_id"),
                rs.getString("username"),
                rs.getLong("sort_id"),
                rs.getString("sort_name"),
                rs.getLong("label_id"),
                rs.getString("label_name"),
                rs.getString("article_cover"),
                rs.getString("article_title"),
                rs.getString("article_content"),
                rs.getString("video_url"),
                rs.getString("view_type"),
                rs.getString("tips"),
                rs.getBoolean("comment_status"),
                rs.getBoolean("recommend_status"),
                rs.getInt("view_count"),
                rs.getInt("like_count"),
                false,
                rs.getInt("comment_count"),
                List.of(),
                rs.getTimestamp("create_time").toLocalDateTime(),
                rs.getTimestamp("update_time").toLocalDateTime());
    }
}
