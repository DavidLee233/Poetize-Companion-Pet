package com.companion.server.music;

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
public class MusicRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public MusicRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<MusicTrack> listPublic() {
        return jdbcTemplate.query(
                "select * from music_track where enabled = true order by sort_order asc, create_time desc, id desc",
                new MapSqlParameterSource(),
                MusicRepository::mapTrack);
    }

    public PageResponse<MusicTrack> listAdmin(PageRequest pageRequest, String search) {
        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("search", search == null ? null : "%" + search + "%")
                .addValue("limit", pageRequest.normalizedSize())
                .addValue("offset", pageRequest.offset());
        String where = " where (:search is null or title like :search or artist like :search or album like :search)";
        Long total = jdbcTemplate.queryForObject("select count(1) from music_track" + where, parameters, Long.class);
        List<MusicTrack> records = jdbcTemplate.query(
                "select * from music_track" + where
                        + " order by sort_order asc, create_time desc, id desc limit :limit offset :offset",
                parameters,
                MusicRepository::mapTrack);
        return new PageResponse<>(pageRequest.normalizedPage(), pageRequest.normalizedSize(), total == null ? 0 : total, records);
    }

    public Optional<MusicTrack> findById(Long id) {
        return jdbcTemplate.query(
                        "select * from music_track where id = :id",
                        new MapSqlParameterSource("id", id),
                        MusicRepository::mapTrack)
                .stream()
                .findFirst();
    }

    public Long insert(
            String title,
            String artist,
            String album,
            String audioUrl,
            String coverUrl,
            String lyrics,
            Integer durationSeconds,
            Integer sortOrder,
            long fileSize) {
        LocalDateTime now = LocalDateTime.now();
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(
                """
                insert into music_track (
                  title, artist, album, audio_url, cover_url, lyrics, duration_seconds,
                  sort_order, enabled, file_size, create_time, update_time
                ) values (
                  :title, :artist, :album, :audioUrl, :coverUrl, :lyrics, :durationSeconds,
                  :sortOrder, true, :fileSize, :now, :now
                )
                """,
                new MapSqlParameterSource()
                        .addValue("title", title)
                        .addValue("artist", artist)
                        .addValue("album", album)
                        .addValue("audioUrl", audioUrl)
                        .addValue("coverUrl", coverUrl)
                        .addValue("lyrics", lyrics)
                        .addValue("durationSeconds", durationSeconds)
                        .addValue("sortOrder", sortOrder)
                        .addValue("fileSize", fileSize)
                        .addValue("now", now),
                keyHolder,
                new String[]{"id"});
        return keyHolder.getKey().longValue();
    }

    public int update(Long id, UpdateMusicTrackRequest request) {
        return jdbcTemplate.update(
                """
                update music_track
                set title = :title, artist = :artist, album = :album, lyrics = :lyrics,
                    duration_seconds = :durationSeconds, sort_order = :sortOrder,
                    enabled = :enabled, update_time = :now
                where id = :id
                """,
                new MapSqlParameterSource()
                        .addValue("id", id)
                        .addValue("title", request.title().trim())
                        .addValue("artist", request.artist().trim())
                        .addValue("album", request.album() == null ? "" : request.album().trim())
                        .addValue("lyrics", request.lyrics() == null ? "" : request.lyrics().trim())
                        .addValue("durationSeconds", request.durationSeconds())
                        .addValue("sortOrder", request.sortOrder())
                        .addValue("enabled", request.enabled())
                        .addValue("now", LocalDateTime.now()));
    }

    public int delete(Long id) {
        return jdbcTemplate.update("delete from music_track where id = :id", new MapSqlParameterSource("id", id));
    }

    private static MusicTrack mapTrack(ResultSet rs, int rowNum) throws SQLException {
        return new MusicTrack(
                rs.getLong("id"),
                rs.getString("title"),
                rs.getString("artist"),
                rs.getString("album"),
                rs.getString("audio_url"),
                rs.getString("cover_url"),
                rs.getString("lyrics"),
                rs.getObject("duration_seconds") == null ? null : rs.getInt("duration_seconds"),
                rs.getInt("sort_order"),
                rs.getBoolean("enabled"),
                rs.getLong("file_size"),
                rs.getTimestamp("create_time").toLocalDateTime(),
                rs.getTimestamp("update_time").toLocalDateTime());
    }
}
