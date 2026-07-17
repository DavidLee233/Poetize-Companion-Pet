package com.companion.server.photo;

import com.companion.server.common.PageRequest;
import com.companion.server.common.PageResponse;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class PhotoWallRepository {

    private static final RowMapper<PhotoWallEntity> PHOTO_ROW_MAPPER = PhotoWallRepository::mapPhoto;

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public PhotoWallRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public PageResponse<PhotoWallEntity> listPublic(PageRequest pageRequest) {
        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("limit", pageRequest.normalizedSize())
                .addValue("offset", pageRequest.offset());
        Long total = jdbcTemplate.queryForObject(
                """
                select count(1)
                from photo_wall p
                where p.audit_status = 'APPROVED' and p.visible_status = true
                """,
                parameters,
                Long.class);
        List<PhotoWallEntity> records = jdbcTemplate.query(
                """
                select p.*, u.username
                from photo_wall p
                join app_user u on u.id = p.user_id
                where p.audit_status = 'APPROVED' and p.visible_status = true
                order by p.create_time desc, p.id desc
                limit :limit offset :offset
                """,
                parameters,
                PHOTO_ROW_MAPPER);
        return new PageResponse<>(pageRequest.normalizedPage(), pageRequest.normalizedSize(), total == null ? 0 : total, records);
    }

    public List<PhotoWallEntity> listMine(Long userId) {
        return jdbcTemplate.query(
                """
                select p.*, u.username
                from photo_wall p
                join app_user u on u.id = p.user_id
                where p.user_id = :userId
                order by p.create_time desc, p.id desc
                """,
                new MapSqlParameterSource("userId", userId),
                PHOTO_ROW_MAPPER);
    }

    public PageResponse<PhotoWallEntity> listAdmin(PageRequest pageRequest, String auditStatus, String search) {
        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("auditStatus", auditStatus)
                .addValue("search", search == null ? null : "%" + search + "%")
                .addValue("limit", pageRequest.normalizedSize())
                .addValue("offset", pageRequest.offset());
        String filter = """
                from photo_wall p
                join app_user u on u.id = p.user_id
                where (:auditStatus is null or p.audit_status = :auditStatus)
                  and (:search is null or u.username like :search or p.photo_name like :search or p.photo_description like :search)
                """;
        Long total = jdbcTemplate.queryForObject("select count(1) " + filter, parameters, Long.class);
        List<PhotoWallEntity> records = jdbcTemplate.query(
                """
                select p.*, u.username
                """ + filter + """
                order by p.create_time desc, p.id desc
                limit :limit offset :offset
                """,
                parameters,
                PHOTO_ROW_MAPPER);
        return new PageResponse<>(pageRequest.normalizedPage(), pageRequest.normalizedSize(), total == null ? 0 : total, records);
    }

    public Optional<PhotoWallEntity> findById(Long id) {
        return jdbcTemplate.query(
                        """
                        select p.*, u.username
                        from photo_wall p
                        join app_user u on u.id = p.user_id
                        where p.id = :id
                        """,
                        new MapSqlParameterSource("id", id),
                        PHOTO_ROW_MAPPER)
                .stream()
                .findFirst();
    }

    public Long insert(Long userId, String photoName, String photoUrl, String photoDescription, long fileSize) {
        LocalDateTime now = LocalDateTime.now();
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(
                """
                insert into photo_wall (
                  user_id, photo_name, photo_url, photo_description, audit_status, visible_status, file_size, create_time, update_time
                ) values (
                  :userId, :photoName, :photoUrl, :photoDescription, 'PENDING', true, :fileSize, :now, :now
                )
                """,
                new MapSqlParameterSource()
                        .addValue("userId", userId)
                        .addValue("photoName", photoName)
                        .addValue("photoUrl", photoUrl)
                        .addValue("photoDescription", photoDescription)
                        .addValue("fileSize", fileSize)
                        .addValue("now", now),
                keyHolder,
                new String[]{"id"});
        return keyHolder.getKey().longValue();
    }

    public void updateAudit(Long id, String auditStatus, boolean visibleStatus) {
        jdbcTemplate.update(
                """
                update photo_wall
                set audit_status = :auditStatus,
                    visible_status = :visibleStatus,
                    update_time = :now
                where id = :id
                """,
                new MapSqlParameterSource()
                        .addValue("id", id)
                        .addValue("auditStatus", auditStatus)
                        .addValue("visibleStatus", visibleStatus)
                        .addValue("now", LocalDateTime.now()));
    }

    public void deleteById(Long id) {
        jdbcTemplate.update("delete from photo_wall where id = :id", new MapSqlParameterSource("id", id));
    }

    private static PhotoWallEntity mapPhoto(ResultSet resultSet, int rowNum) throws SQLException {
        return new PhotoWallEntity(
                resultSet.getLong("id"),
                resultSet.getLong("user_id"),
                resultSet.getString("username"),
                resultSet.getString("photo_name"),
                resultSet.getString("photo_url"),
                resultSet.getString("photo_description"),
                resultSet.getString("audit_status"),
                resultSet.getBoolean("visible_status"),
                resultSet.getLong("file_size"),
                resultSet.getTimestamp("create_time").toLocalDateTime(),
                resultSet.getTimestamp("update_time").toLocalDateTime());
    }
}
