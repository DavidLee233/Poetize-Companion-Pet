package com.companion.server.user;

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
public class UserRepository {

    private static final RowMapper<UserEntity> USER_ROW_MAPPER = UserRepository::mapUser;

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public UserRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<UserEntity> findById(Long id) {
        return jdbcTemplate.query(
                        "select * from app_user where id = :id",
                        new MapSqlParameterSource("id", id),
                        USER_ROW_MAPPER)
                .stream()
                .findFirst();
    }

    public Optional<UserEntity> findByAccount(String account) {
        return jdbcTemplate.query(
                        """
                        select * from app_user
                        where username = :account or email = :account or phone_number = :account
                        """,
                        new MapSqlParameterSource("account", account),
                        USER_ROW_MAPPER)
                .stream()
                .findFirst();
    }

    public Optional<UserEntity> findByEmailOrPhone(String place) {
        return jdbcTemplate.query(
                        "select * from app_user where email = :place or phone_number = :place",
                        new MapSqlParameterSource("place", place),
                        USER_ROW_MAPPER)
                .stream()
                .findFirst();
    }

    public boolean existsByUsername(String username) {
        Integer count = jdbcTemplate.queryForObject(
                "select count(1) from app_user where username = :username",
                new MapSqlParameterSource("username", username),
                Integer.class);
        return count != null && count > 0;
    }

    public boolean existsByUsernameExcludingId(String username, Long userId) {
        return existsExcludingId("username", username, userId);
    }

    public boolean existsByEmail(String email) {
        Integer count = jdbcTemplate.queryForObject(
                "select count(1) from app_user where email = :email",
                new MapSqlParameterSource("email", email),
                Integer.class);
        return count != null && count > 0;
    }

    public boolean existsByEmailExcludingId(String email, Long userId) {
        return existsExcludingId("email", email, userId);
    }

    public boolean existsByPhone(String phoneNumber) {
        Integer count = jdbcTemplate.queryForObject(
                "select count(1) from app_user where phone_number = :phone",
                new MapSqlParameterSource("phone", phoneNumber),
                Integer.class);
        return count != null && count > 0;
    }

    public boolean existsByPhoneExcludingId(String phoneNumber, Long userId) {
        return existsExcludingId("phone_number", phoneNumber, userId);
    }

    public Long insert(String username, String passwordHash, String email, String phoneNumber, String avatar) {
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        LocalDateTime now = LocalDateTime.now();
        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("username", username)
                .addValue("passwordHash", passwordHash)
                .addValue("email", email)
                .addValue("phoneNumber", phoneNumber)
                .addValue("avatar", avatar)
                .addValue("now", now);
        jdbcTemplate.update(
                """
                insert into app_user (
                  username, password_hash, email, phone_number, user_status, gender, avatar,
                  introduction, user_type, user_level, create_time, update_time
                ) values (
                  :username, :passwordHash, :email, :phoneNumber, true, 0, :avatar,
                  '', 2, 1, :now, :now
                )
                """,
                parameters,
                keyHolder,
                new String[]{"id"});
        return keyHolder.getKey().longValue();
    }

    public void updateProfile(
            Long id,
            String username,
            String email,
            String phoneNumber,
            Integer gender,
            String avatar,
            String introduction) {
        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("id", id)
                .addValue("username", username)
                .addValue("email", email)
                .addValue("phoneNumber", phoneNumber)
                .addValue("gender", gender)
                .addValue("avatar", avatar)
                .addValue("introduction", introduction)
                .addValue("now", LocalDateTime.now());
        jdbcTemplate.update(
                """
                update app_user
                set username = :username,
                    email = :email,
                    phone_number = :phoneNumber,
                    gender = :gender,
                    avatar = :avatar,
                    introduction = :introduction,
                    update_time = :now
                where id = :id
                """,
                parameters);
    }

    private boolean existsExcludingId(String column, String value, Long userId) {
        Integer count = jdbcTemplate.queryForObject(
                "select count(1) from app_user where " + column + " = :value and id <> :userId",
                new MapSqlParameterSource().addValue("value", value).addValue("userId", userId),
                Integer.class);
        return count != null && count > 0;
    }

    public void updatePassword(Long id, String passwordHash) {
        jdbcTemplate.update(
                "update app_user set password_hash = :passwordHash, update_time = :now where id = :id",
                new MapSqlParameterSource()
                        .addValue("id", id)
                        .addValue("passwordHash", passwordHash)
                        .addValue("now", LocalDateTime.now()));
    }

    public List<UserProfile> searchByUsername(String keyword) {
        return jdbcTemplate.query(
                """
                select * from app_user
                where username like :keyword
                order by create_time desc
                limit 5
                """,
                new MapSqlParameterSource("keyword", "%" + keyword + "%"),
                (rs, rowNum) -> mapUser(rs, rowNum).toProfile());
    }

    private static UserEntity mapUser(ResultSet resultSet, int rowNum) throws SQLException {
        return new UserEntity(
                resultSet.getLong("id"),
                resultSet.getString("username"),
                resultSet.getString("password_hash"),
                resultSet.getString("phone_number"),
                resultSet.getString("email"),
                resultSet.getBoolean("user_status"),
                resultSet.getInt("gender"),
                resultSet.getString("avatar"),
                resultSet.getString("introduction"),
                resultSet.getInt("user_type"),
                resultSet.getInt("user_level"),
                resultSet.getTimestamp("create_time").toLocalDateTime(),
                resultSet.getTimestamp("update_time").toLocalDateTime());
    }
}
