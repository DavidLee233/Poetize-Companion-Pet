package com.companion.server.pet;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class PetRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public PetRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<PetProfile> findByUserId(Long userId) {
        return jdbcTemplate.query(
                        "select * from companion_pet where user_id = :userId",
                        new MapSqlParameterSource("userId", userId),
                        PetRepository::mapProfile)
                .stream().findFirst();
    }

    public PetProfile create(Long userId) {
        LocalDateTime now = LocalDateTime.now();
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(
                """
                insert into companion_pet (
                  user_id, pet_name, species_code, pet_level, experience, mood, hunger, energy,
                  last_daily_care_date, last_interaction_time, create_time, update_time
                ) values (
                  :userId, '小伙伴', 'CAT', 1, 0, 80, 70, 80,
                  null, null, :now, :now
                )
                """,
                new MapSqlParameterSource().addValue("userId", userId).addValue("now", now),
                keyHolder,
                new String[]{"id"});
        return findByUserId(userId).orElseThrow();
    }

    public void updateProfile(Long userId, String petName, String speciesCode) {
        jdbcTemplate.update(
                "update companion_pet set pet_name = :petName, species_code = :speciesCode, update_time = :now where user_id = :userId",
                new MapSqlParameterSource()
                        .addValue("userId", userId)
                        .addValue("petName", petName)
                        .addValue("speciesCode", speciesCode)
                        .addValue("now", LocalDateTime.now()));
    }

    public void updateState(
            Long userId, int experience, int level, int mood, int hunger, int energy,
            LocalDate dailyCareDate, LocalDateTime interactionTime) {
        jdbcTemplate.update(
                """
                update companion_pet
                set experience = :experience, pet_level = :level, mood = :mood,
                    hunger = :hunger, energy = :energy,
                    last_daily_care_date = :dailyCareDate,
                    last_interaction_time = :interactionTime,
                    update_time = :now
                where user_id = :userId
                """,
                new MapSqlParameterSource()
                        .addValue("userId", userId)
                        .addValue("experience", experience)
                        .addValue("level", level)
                        .addValue("mood", mood)
                        .addValue("hunger", hunger)
                        .addValue("energy", energy)
                        .addValue("dailyCareDate", dailyCareDate)
                        .addValue("interactionTime", interactionTime)
                        .addValue("now", LocalDateTime.now()));
    }

    public List<PetSpeciesConfig> listSpecies(boolean enabledOnly) {
        return jdbcTemplate.query(
                "select * from pet_species_config " + (enabledOnly ? "where enabled = true " : "") + "order by sort_order asc, species_code asc",
                new MapSqlParameterSource(),
                PetRepository::mapSpecies);
    }

    public boolean isSpeciesEnabled(String speciesCode) {
        Integer count = jdbcTemplate.queryForObject(
                "select count(1) from pet_species_config where species_code = :code and enabled = true",
                new MapSqlParameterSource("code", speciesCode),
                Integer.class);
        return count != null && count > 0;
    }

    public Optional<PetSpeciesConfig> findEnabledSpecies(String speciesCode) {
        return jdbcTemplate.query(
                        "select * from pet_species_config where species_code = :code and enabled = true",
                        new MapSqlParameterSource("code", speciesCode),
                        PetRepository::mapSpecies)
                .stream().findFirst();
    }

    public boolean isSpeciesRedeemed(Long userId, String speciesCode) {
        Integer count = jdbcTemplate.queryForObject(
                "select count(1) from user_pet_unlock where user_id = :userId and species_code = :code",
                new MapSqlParameterSource("userId", userId).addValue("code", speciesCode),
                Integer.class);
        return count != null && count > 0;
    }

    public List<String> listRedeemedSpecies(Long userId) {
        return jdbcTemplate.query(
                "select species_code from user_pet_unlock where user_id = :userId",
                new MapSqlParameterSource("userId", userId),
                (rs, rowNum) -> rs.getString("species_code"));
    }

    public void redeemSpecies(Long userId, String speciesCode, int scoreSnapshot) {
        jdbcTemplate.update(
                """
                insert into user_pet_unlock (user_id, species_code, unlock_source, score_snapshot, create_time)
                values (:userId, :code, 'GAME_SCORE', :score, :now)
                """,
                new MapSqlParameterSource("userId", userId)
                        .addValue("code", speciesCode)
                        .addValue("score", scoreSnapshot)
                        .addValue("now", LocalDateTime.now()));
    }

    public int updateSpecies(String speciesCode, UpdatePetSpeciesConfigRequest request) {
        return jdbcTemplate.update(
                """
                update pet_species_config
                set display_name = :displayName, description = :description,
                    enabled = :enabled, sort_order = :sortOrder,
                    unlock_tier = :unlockTier, required_score = :requiredScore,
                    membership_only = :membershipOnly
                where species_code = :speciesCode
                """,
                new MapSqlParameterSource()
                        .addValue("speciesCode", speciesCode)
                        .addValue("displayName", request.displayName().trim())
                        .addValue("description", request.description() == null ? "" : request.description().trim())
                        .addValue("enabled", request.enabled())
                        .addValue("sortOrder", request.sortOrder())
                        .addValue("unlockTier", request.unlockTier().trim().toUpperCase())
                        .addValue("requiredScore", request.requiredScore())
                        .addValue("membershipOnly", request.membershipOnly()));
    }

    private static PetProfile mapProfile(ResultSet rs, int rowNum) throws SQLException {
        return new PetProfile(
                rs.getLong("id"), rs.getLong("user_id"), rs.getString("pet_name"), rs.getString("species_code"),
                rs.getInt("pet_level"), rs.getInt("experience"), rs.getInt("mood"), rs.getInt("hunger"), rs.getInt("energy"),
                rs.getDate("last_daily_care_date") == null ? null : rs.getDate("last_daily_care_date").toLocalDate(),
                rs.getTimestamp("last_interaction_time") == null ? null : rs.getTimestamp("last_interaction_time").toLocalDateTime(),
                rs.getTimestamp("create_time").toLocalDateTime(), rs.getTimestamp("update_time").toLocalDateTime());
    }

    private static PetSpeciesConfig mapSpecies(ResultSet rs, int rowNum) throws SQLException {
        return new PetSpeciesConfig(
                rs.getString("species_code"), rs.getString("display_name"), rs.getString("description"),
                rs.getBoolean("enabled"), rs.getInt("sort_order"), rs.getString("unlock_tier"),
                rs.getInt("required_score"), rs.getBoolean("membership_only"));
    }
}
