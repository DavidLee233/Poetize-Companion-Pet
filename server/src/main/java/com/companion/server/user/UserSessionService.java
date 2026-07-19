package com.companion.server.user;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class UserSessionService {

    private final NamedParameterJdbcTemplate jdbcTemplate;
    private final UserRepository userRepository;

    public UserSessionService(NamedParameterJdbcTemplate jdbcTemplate, UserRepository userRepository) {
        this.jdbcTemplate = jdbcTemplate;
        this.userRepository = userRepository;
    }

    public String createSession(Long userId) {
        String token = "app_" + UUID.randomUUID().toString().replace("-", "");
        LocalDateTime expiresAt = LocalDateTime.now().plusDays(7);
        jdbcTemplate.update(
                """
                insert into user_session (access_token, user_id, expires_at, create_time)
                values (:token, :userId, :expiresAt, :now)
                """,
                new MapSqlParameterSource()
                        .addValue("token", token)
                        .addValue("userId", userId)
                        .addValue("expiresAt", expiresAt)
                        .addValue("now", LocalDateTime.now()));
        return token;
    }

    public UserProfile getUserByToken(String token) {
        Long userId = jdbcTemplate.query(
                        """
                        select user_id from user_session
                        where access_token = :token and expires_at > :now
                        order by id desc
                        limit 1
                        """,
                        new MapSqlParameterSource()
                                .addValue("token", token)
                                .addValue("now", LocalDateTime.now()),
                        (rs, rowNum) -> rs.getLong("user_id"))
                .stream()
                .findFirst()
                .orElse(null);
        if (userId == null) {
            return null;
        }
        Optional<UserEntity> user = userRepository.findById(userId);
        return user.map(UserEntity::toProfile).orElse(null);
    }

    public void revoke(String token) {
        jdbcTemplate.update(
                "delete from user_session where access_token = :token",
                new MapSqlParameterSource("token", token));
    }

    public void revokeAll(Long userId) {
        jdbcTemplate.update(
                "delete from user_session where user_id = :userId",
                new MapSqlParameterSource("userId", userId));
    }
}
