package com.companion.server.admin;

import com.companion.server.common.PageRequest;
import com.companion.server.common.PageResponse;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

@Repository
public class AdminUserRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public AdminUserRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public PageResponse<AdminUserView> list(AdminUserQuery query) {
        PageRequest pageRequest = new PageRequest(query.page(), query.size());
        StringBuilder where = new StringBuilder(" where 1=1 ");
        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("limit", pageRequest.normalizedSize())
                .addValue("offset", pageRequest.offset());
        if (query.userStatus() != null) {
            where.append(" and user_status = :userStatus");
            parameters.addValue("userStatus", query.userStatus());
        }
        if (query.userType() != null) {
            where.append(" and user_type = :userType");
            parameters.addValue("userType", query.userType());
        }
        if (query.userLevel() != null) {
            where.append(" and user_level = :userLevel");
            parameters.addValue("userLevel", query.userLevel());
        }
        if (StringUtils.hasText(query.search())) {
            where.append(" and (username like :keyword or email like :keyword or phone_number like :keyword)");
            parameters.addValue("keyword", "%" + query.search().trim() + "%");
        }
        Long total = jdbcTemplate.queryForObject("select count(1) from app_user " + where, parameters, Long.class);
        List<AdminUserView> records = jdbcTemplate.query(
                "select * from app_user " + where + " order by create_time desc limit :limit offset :offset",
                parameters,
                AdminUserRepository::mapUser);
        return new PageResponse<>(pageRequest.normalizedPage(), pageRequest.normalizedSize(), total == null ? 0 : total, records);
    }

    public Optional<AdminUserView> findById(Long userId) {
        return jdbcTemplate.query(
                        "select * from app_user where id = :id",
                        new MapSqlParameterSource("id", userId),
                        AdminUserRepository::mapUser)
                .stream()
                .findFirst();
    }

    public void updateStatus(Long userId, Boolean enabled) {
        jdbcTemplate.update(
                "update app_user set user_status = :enabled, update_time = current_timestamp where id = :id",
                new MapSqlParameterSource().addValue("id", userId).addValue("enabled", enabled));
    }

    public void updateUserType(Long userId, Integer userType) {
        jdbcTemplate.update(
                "update app_user set user_type = :userType, update_time = current_timestamp where id = :id",
                new MapSqlParameterSource().addValue("id", userId).addValue("userType", userType));
    }

    public void updateUserLevel(Long userId, Integer userLevel) {
        jdbcTemplate.update(
                "update app_user set user_level = :userLevel, update_time = current_timestamp where id = :id",
                new MapSqlParameterSource().addValue("id", userId).addValue("userLevel", userLevel));
    }

    private static AdminUserView mapUser(ResultSet rs, int rowNum) throws SQLException {
        return new AdminUserView(
                rs.getLong("id"),
                rs.getString("username"),
                rs.getString("email"),
                rs.getString("phone_number"),
                rs.getBoolean("user_status"),
                rs.getInt("gender"),
                rs.getString("avatar"),
                rs.getString("introduction"),
                rs.getInt("user_type"),
                rs.getInt("user_level"),
                rs.getTimestamp("create_time").toLocalDateTime(),
                rs.getTimestamp("update_time").toLocalDateTime());
    }
}
