package com.companion.server.category;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class CategoryRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public CategoryRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<SortItem> listSorts() {
        return jdbcTemplate.query(
                """
                select s.id, s.sort_name, s.sort_description, s.sort_type, s.priority,
                       (select count(1) from blog_article a where a.sort_id = s.id) as count_of_sort
                from article_sort s
                order by s.priority asc, s.id asc
                """,
                new MapSqlParameterSource(),
                (rs, rowNum) -> mapSort(rs, List.of()));
    }

    public List<LabelItem> listLabels() {
        return jdbcTemplate.query(
                """
                select l.id, l.sort_id, l.label_name, l.label_description,
                       (select count(1) from blog_article a where a.label_id = l.id) as count_of_label
                from article_label l
                order by l.sort_id asc, l.id asc
                """,
                new MapSqlParameterSource(),
                CategoryRepository::mapLabel);
    }

    public Optional<SortItem> findSortById(Long id) {
        return jdbcTemplate.query(
                        """
                        select s.id, s.sort_name, s.sort_description, s.sort_type, s.priority,
                               (select count(1) from blog_article a where a.sort_id = s.id) as count_of_sort
                        from article_sort s
                        where s.id = :id
                        """,
                        new MapSqlParameterSource("id", id),
                        (rs, rowNum) -> mapSort(rs, List.of()))
                .stream()
                .findFirst();
    }

    public Optional<LabelItem> findLabelById(Long id) {
        return jdbcTemplate.query(
                        """
                        select l.id, l.sort_id, l.label_name, l.label_description,
                               (select count(1) from blog_article a where a.label_id = l.id) as count_of_label
                        from article_label l
                        where l.id = :id
                        """,
                        new MapSqlParameterSource("id", id),
                        CategoryRepository::mapLabel)
                .stream()
                .findFirst();
    }

    public Long insertSort(SaveSortRequest request) {
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(
                """
                insert into article_sort (sort_name, sort_description, sort_type, priority)
                values (:sortName, :sortDescription, :sortType, :priority)
                """,
                new MapSqlParameterSource()
                        .addValue("sortName", request.sortName().trim())
                        .addValue("sortDescription", request.sortDescription().trim())
                        .addValue("sortType", request.sortType())
                        .addValue("priority", request.priority()),
                keyHolder,
                new String[]{"id"});
        return keyHolder.getKey().longValue();
    }

    public void updateSort(Long id, SaveSortRequest request) {
        jdbcTemplate.update(
                """
                update article_sort
                set sort_name = :sortName,
                    sort_description = :sortDescription,
                    sort_type = :sortType,
                    priority = :priority
                where id = :id
                """,
                new MapSqlParameterSource()
                        .addValue("id", id)
                        .addValue("sortName", request.sortName().trim())
                        .addValue("sortDescription", request.sortDescription().trim())
                        .addValue("sortType", request.sortType())
                        .addValue("priority", request.priority()));
    }

    public int deleteSort(Long id) {
        return jdbcTemplate.update(
                "delete from article_sort where id = :id",
                new MapSqlParameterSource("id", id));
    }

    public Long insertLabel(SaveLabelRequest request) {
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(
                """
                insert into article_label (sort_id, label_name, label_description)
                values (:sortId, :labelName, :labelDescription)
                """,
                new MapSqlParameterSource()
                        .addValue("sortId", request.sortId())
                        .addValue("labelName", request.labelName().trim())
                        .addValue("labelDescription", request.labelDescription().trim()),
                keyHolder,
                new String[]{"id"});
        return keyHolder.getKey().longValue();
    }

    public void updateLabel(Long id, SaveLabelRequest request) {
        jdbcTemplate.update(
                """
                update article_label
                set sort_id = :sortId,
                    label_name = :labelName,
                    label_description = :labelDescription
                where id = :id
                """,
                new MapSqlParameterSource()
                        .addValue("id", id)
                        .addValue("sortId", request.sortId())
                        .addValue("labelName", request.labelName().trim())
                        .addValue("labelDescription", request.labelDescription().trim()));
    }

    public int deleteLabel(Long id) {
        return jdbcTemplate.update(
                "delete from article_label where id = :id",
                new MapSqlParameterSource("id", id));
    }

    private static SortItem mapSort(ResultSet rs, List<LabelItem> labels) throws SQLException {
        return new SortItem(
                rs.getLong("id"),
                rs.getString("sort_name"),
                rs.getString("sort_description"),
                rs.getInt("sort_type"),
                rs.getInt("priority"),
                rs.getInt("count_of_sort"),
                labels);
    }

    private static LabelItem mapLabel(ResultSet rs, int rowNum) throws SQLException {
        return new LabelItem(
                rs.getLong("id"),
                rs.getLong("sort_id"),
                rs.getString("label_name"),
                rs.getString("label_description"),
                rs.getInt("count_of_label"));
    }
}
