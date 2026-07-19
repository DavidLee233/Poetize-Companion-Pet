package com.companion.server.membership;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class MembershipRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public MembershipRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<PlanRow> listEnabledPlans() {
        return jdbcTemplate.query("""
                select * from membership_plan
                where enabled = true
                order by sort_order asc, id asc
                """, MembershipRepository::mapPlan);
    }

    public Optional<ActiveMembershipRow> findActiveByUserId(Long userId, LocalDateTime now) {
        return jdbcTemplate.query("""
                        select m.start_time, m.end_time, p.*
                        from user_membership m
                        inner join membership_plan p on p.id = m.plan_id
                        where m.user_id = :userId and m.status = 'ACTIVE'
                          and m.start_time <= :now and m.end_time > :now and p.enabled = true
                        order by m.end_time desc limit 1
                        """,
                new MapSqlParameterSource("userId", userId).addValue("now", now),
                (rs, rowNum) -> new ActiveMembershipRow(mapPlan(rs, rowNum),
                        rs.getTimestamp("start_time").toLocalDateTime(),
                        rs.getTimestamp("end_time").toLocalDateTime()))
                .stream().findFirst();
    }

    private static PlanRow mapPlan(ResultSet rs, int rowNum) throws SQLException {
        return new PlanRow(rs.getLong("id"), rs.getString("plan_code"), rs.getString("display_name"),
                rs.getString("description"), rs.getInt("duration_days"), rs.getString("entitlements"),
                rs.getInt("sort_order"));
    }

    public record PlanRow(Long id, String planCode, String displayName, String description,
                          Integer durationDays, String entitlements, Integer sortOrder) {
    }

    public record ActiveMembershipRow(PlanRow plan, LocalDateTime startTime, LocalDateTime endTime) {
    }
}
