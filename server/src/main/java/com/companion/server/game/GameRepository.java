package com.companion.server.game;

import com.companion.server.common.PageRequest;
import com.companion.server.common.PageResponse;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class GameRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public GameRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<GameConfig> listConfigs(boolean enabledOnly) {
        String sql = "select * from game_config " + (enabledOnly ? "where enabled = true " : "") + "order by game_code";
        return jdbcTemplate.query(sql, new MapSqlParameterSource(), GameRepository::mapConfig);
    }

    public Optional<GameConfig> findConfig(String gameCode) {
        return jdbcTemplate.query(
                        "select * from game_config where game_code = :gameCode",
                        new MapSqlParameterSource("gameCode", gameCode),
                        GameRepository::mapConfig)
                .stream().findFirst();
    }

    public int updateConfig(String gameCode, UpdateGameConfigRequest request) {
        return jdbcTemplate.update("""
                update game_config
                set display_name = :displayName, description = :description, enabled = :enabled,
                    gravity = :gravity, jump_strength = :jumpStrength,
                    obstacle_speed = :obstacleSpeed, gap_size = :gapSize
                where game_code = :gameCode
                """, new MapSqlParameterSource()
                .addValue("gameCode", gameCode)
                .addValue("displayName", request.displayName().trim())
                .addValue("description", request.description() == null ? "" : request.description().trim())
                .addValue("enabled", request.enabled())
                .addValue("gravity", request.gravity())
                .addValue("jumpStrength", request.jumpStrength())
                .addValue("obstacleSpeed", request.obstacleSpeed())
                .addValue("gapSize", request.gapSize()));
    }

    public GameScore insertScore(Long userId, String gameCode, int score, int durationSeconds) {
        LocalDateTime now = LocalDateTime.now();
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update("""
                insert into game_score (user_id, game_code, score, duration_seconds, create_time)
                values (:userId, :gameCode, :score, :durationSeconds, :now)
                """, new MapSqlParameterSource()
                .addValue("userId", userId)
                .addValue("gameCode", gameCode)
                .addValue("score", score)
                .addValue("durationSeconds", durationSeconds)
                .addValue("now", now), keyHolder, new String[]{"id"});
        return findScore(keyHolder.getKey().longValue()).orElseThrow();
    }

    public int keepBestScores(Long userId, String gameCode, int limit) {
        return jdbcTemplate.update(
                """
                delete from game_score
                where user_id = :userId and game_code = :gameCode
                  and id not in (
                    select id from (
                      select id from game_score
                      where user_id = :userId and game_code = :gameCode
                      order by score desc, duration_seconds asc, create_time asc, id asc
                      limit :limit
                    ) kept_scores
                  )
                """,
                new MapSqlParameterSource("userId", userId)
                        .addValue("gameCode", gameCode)
                        .addValue("limit", limit));
    }

    public List<GameScore> leaderboard(String gameCode, int size) {
        return jdbcTemplate.query("""
                select s.*, u.username from game_score s join app_user u on u.id = s.user_id
                where s.game_code = :gameCode
                  and not exists (
                    select 1 from game_score better
                    where better.user_id = s.user_id and better.game_code = s.game_code
                      and (
                        better.score > s.score
                        or (better.score = s.score and better.duration_seconds < s.duration_seconds)
                        or (better.score = s.score and better.duration_seconds = s.duration_seconds and better.create_time < s.create_time)
                        or (better.score = s.score and better.duration_seconds = s.duration_seconds and better.create_time = s.create_time and better.id < s.id)
                      )
                  )
                order by s.score desc, s.duration_seconds asc, s.create_time asc limit :limit
                """, new MapSqlParameterSource("gameCode", gameCode).addValue("limit", size), GameRepository::mapScore);
    }

    public List<GameScore> listMine(Long userId, String gameCode) {
        return jdbcTemplate.query("""
                select s.*, u.username from game_score s join app_user u on u.id = s.user_id
                where s.user_id = :userId and s.game_code = :gameCode
                order by s.score desc, s.duration_seconds asc, s.create_time asc, s.id asc limit 3
                """, new MapSqlParameterSource("userId", userId).addValue("gameCode", gameCode), GameRepository::mapScore);
    }

    public int totalBestScore(Long userId) {
        Integer total = jdbcTemplate.queryForObject(
                """
                select coalesce(sum(best_score), 0)
                from (select max(score) as best_score from game_score where user_id = :userId group by game_code) best
                """,
                new MapSqlParameterSource("userId", userId),
                Integer.class);
        return total == null ? 0 : total;
    }

    public PageResponse<GameScore> listAdmin(PageRequest pageRequest, String gameCode, String search) {
        String where = " where (:gameCode is null or s.game_code = :gameCode) and (:search is null or u.username like :search)";
        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("gameCode", gameCode)
                .addValue("search", search == null || search.isBlank() ? null : "%" + search.trim() + "%")
                .addValue("limit", pageRequest.normalizedSize())
                .addValue("offset", pageRequest.offset());
        Long total = jdbcTemplate.queryForObject(
                "select count(1) from game_score s join app_user u on u.id = s.user_id" + where,
                parameters, Long.class);
        List<GameScore> records = jdbcTemplate.query(
                "select s.*, u.username from game_score s join app_user u on u.id = s.user_id" + where
                        + " order by s.create_time desc limit :limit offset :offset",
                parameters, GameRepository::mapScore);
        return new PageResponse<>(pageRequest.normalizedPage(), pageRequest.normalizedSize(), total == null ? 0 : total, records);
    }

    public int deleteScore(Long id) {
        return jdbcTemplate.update("delete from game_score where id = :id", new MapSqlParameterSource("id", id));
    }

    private Optional<GameScore> findScore(Long id) {
        return jdbcTemplate.query("""
                        select s.*, u.username from game_score s join app_user u on u.id = s.user_id where s.id = :id
                        """, new MapSqlParameterSource("id", id), GameRepository::mapScore)
                .stream().findFirst();
    }

    private static GameConfig mapConfig(ResultSet rs, int rowNum) throws SQLException {
        return new GameConfig(rs.getString("game_code"), rs.getString("display_name"), rs.getString("description"),
                rs.getBoolean("enabled"), rs.getInt("gravity"), rs.getInt("jump_strength"),
                rs.getInt("obstacle_speed"), rs.getInt("gap_size"));
    }

    private static GameScore mapScore(ResultSet rs, int rowNum) throws SQLException {
        return new GameScore(rs.getLong("id"), rs.getLong("user_id"), rs.getString("username"),
                rs.getString("game_code"), rs.getInt("score"), rs.getInt("duration_seconds"),
                rs.getTimestamp("create_time").toLocalDateTime());
    }
}
