package com.companion.server.notification;

import com.companion.server.common.PageRequest;
import com.companion.server.common.PageResponse;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class NotificationRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public NotificationRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void upsert(Long recipientUserId, Long actorUserId, String eventType, String sourceType,
                       Long sourceId, String sourceTitle, Long commentId, String content) {
        if (recipientUserId == null || recipientUserId.equals(actorUserId)) return;
        jdbcTemplate.update("""
                insert into interaction_notification (
                  recipient_user_id, actor_user_id, event_type, source_type, source_id,
                  source_title, comment_id, content, read_status, create_time
                ) values (
                  :recipientUserId, :actorUserId, :eventType, :sourceType, :sourceId,
                  :sourceTitle, :commentId, :content, false, :now
                )
                on duplicate key update source_title = values(source_title), content = values(content),
                  read_status = false, create_time = values(create_time)
                """, parameters(recipientUserId, actorUserId, eventType, sourceType, sourceId, commentId)
                .addValue("sourceTitle", sourceTitle == null ? "" : sourceTitle)
                .addValue("content", content == null ? "" : content)
                .addValue("now", LocalDateTime.now()));
    }

    public void deleteEvent(Long recipientUserId, Long actorUserId, String eventType,
                            String sourceType, Long sourceId, Long commentId) {
        jdbcTemplate.update("""
                delete from interaction_notification
                where recipient_user_id = :recipientUserId and actor_user_id = :actorUserId
                  and event_type = :eventType and source_type = :sourceType
                  and source_id = :sourceId and comment_id = :commentId
                """, parameters(recipientUserId, actorUserId, eventType, sourceType, sourceId, commentId));
    }

    public void deleteByCommentIds(List<Long> commentIds) {
        if (commentIds == null || commentIds.isEmpty()) return;
        jdbcTemplate.update("delete from interaction_notification where comment_id in (:commentIds)",
                new MapSqlParameterSource("commentIds", commentIds));
    }

    public void createSystem(Long recipientUserId, String eventType, String sourceType,
                             Long sourceId, String sourceTitle, String content) {
        if (recipientUserId == null) return;
        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("recipientUserId", recipientUserId).addValue("eventType", eventType)
                .addValue("sourceType", sourceType).addValue("sourceId", sourceId)
                .addValue("sourceTitle", sourceTitle == null ? "" : sourceTitle)
                .addValue("content", content == null ? "" : content).addValue("now", LocalDateTime.now());
        jdbcTemplate.update("delete from interaction_notification where recipient_user_id=:recipientUserId and event_type=:eventType and source_type=:sourceType and source_id=:sourceId", parameters);
        jdbcTemplate.update("""
                insert into interaction_notification (
                  recipient_user_id, actor_user_id, event_type, source_type, source_id,
                  source_title, comment_id, content, read_status, create_time
                ) values (:recipientUserId, null, :eventType, :sourceType, :sourceId,
                  :sourceTitle, 0, :content, false, :now)
                """, parameters);
    }

    public PageResponse<InteractionNotification> list(Long recipientUserId, boolean unreadOnly, PageRequest pageRequest) {
        String where = " where n.recipient_user_id = :recipientUserId " + (unreadOnly ? "and n.read_status = false " : "");
        MapSqlParameterSource parameters = new MapSqlParameterSource("recipientUserId", recipientUserId)
                .addValue("limit", pageRequest.normalizedSize()).addValue("offset", pageRequest.offset());
        Long total = jdbcTemplate.queryForObject("select count(1) from interaction_notification n" + where, parameters, Long.class);
        List<InteractionNotification> records = jdbcTemplate.query("""
                select n.*, coalesce(u.username, '商城系统') as actor_username
                from interaction_notification n left join app_user u on u.id = n.actor_user_id
                """ + where + "order by n.create_time desc, n.id desc limit :limit offset :offset", parameters,
                NotificationRepository::mapNotification);
        return new PageResponse<>(pageRequest.normalizedPage(), pageRequest.normalizedSize(), total == null ? 0 : total, records);
    }

    public long unreadCount(Long recipientUserId) {
        Long count = jdbcTemplate.queryForObject(
                "select count(1) from interaction_notification where recipient_user_id = :userId and read_status = false",
                new MapSqlParameterSource("userId", recipientUserId), Long.class);
        return count == null ? 0 : count;
    }

    public int markRead(Long id, Long recipientUserId) {
        return jdbcTemplate.update("update interaction_notification set read_status = true where id = :id and recipient_user_id = :userId",
                new MapSqlParameterSource("id", id).addValue("userId", recipientUserId));
    }

    public void markAllRead(Long recipientUserId) {
        jdbcTemplate.update("update interaction_notification set read_status = true where recipient_user_id = :userId",
                new MapSqlParameterSource("userId", recipientUserId));
    }

    private MapSqlParameterSource parameters(Long recipientUserId, Long actorUserId, String eventType,
                                               String sourceType, Long sourceId, Long commentId) {
        return new MapSqlParameterSource().addValue("recipientUserId", recipientUserId).addValue("actorUserId", actorUserId)
                .addValue("eventType", eventType).addValue("sourceType", sourceType).addValue("sourceId", sourceId)
                .addValue("commentId", commentId == null ? 0L : commentId);
    }

    private static InteractionNotification mapNotification(ResultSet rs, int rowNum) throws SQLException {
        long commentId = rs.getLong("comment_id");
        long actorUserId = rs.getLong("actor_user_id");
        boolean actorMissing = rs.wasNull();
        return new InteractionNotification(rs.getLong("id"), rs.getLong("recipient_user_id"), actorMissing ? null : actorUserId,
                rs.getString("actor_username"), rs.getString("event_type"), rs.getString("source_type"),
                rs.getLong("source_id"), rs.getString("source_title"), commentId == 0 ? null : commentId,
                rs.getString("content"), rs.getBoolean("read_status"), rs.getTimestamp("create_time").toLocalDateTime());
    }
}
