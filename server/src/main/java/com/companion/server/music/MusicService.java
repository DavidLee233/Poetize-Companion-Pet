package com.companion.server.music;

import com.companion.server.api.ApiException;
import com.companion.server.common.PageRequest;
import com.companion.server.common.PageResponse;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class MusicService {

    private static final long MAX_AUDIO_SIZE = 100L * 1024 * 1024;
    private static final long MAX_COVER_SIZE = 10L * 1024 * 1024;
    private static final Set<String> AUDIO_EXTENSIONS = Set.of(".mp3", ".wav", ".ogg", ".m4a", ".aac", ".flac");
    private static final Set<String> COVER_EXTENSIONS = Set.of(".jpg", ".jpeg", ".png", ".gif", ".webp");
    private static final DateTimeFormatter DIRECTORY_FORMATTER = DateTimeFormatter.ofPattern("yyyyMM");

    private final MusicRepository musicRepository;
    private final Path uploadDir;

    public MusicService(MusicRepository musicRepository, @Value("${app.upload-dir:./uploads}") String uploadDir) {
        this.musicRepository = musicRepository;
        this.uploadDir = Path.of(uploadDir).toAbsolutePath().normalize();
    }

    public List<MusicTrack> listPublic() {
        return musicRepository.listPublic();
    }

    public PageResponse<MusicTrack> listAdmin(Integer page, Integer size, String search) {
        return musicRepository.listAdmin(
                new PageRequest(page, size),
                StringUtils.hasText(search) ? search.trim() : null);
    }

    @Transactional
    public MusicTrack upload(
            MultipartFile audioFile,
            MultipartFile coverFile,
            String title,
            String artist,
            String album,
            String lyrics,
            Integer durationSeconds,
            Integer sortOrder) {
        String normalizedTitle = requiredText(title, "歌曲名称不能为空", 128);
        String normalizedArtist = requiredText(artist, "歌手不能为空", 128);
        String normalizedAlbum = optionalText(album, 128, "专辑名称不能超过 128 个字符");
        String normalizedLyrics = optionalText(lyrics, 20000, "歌词不能超过 20000 个字符");
        validateDuration(durationSeconds);
        validateFile(audioFile, MAX_AUDIO_SIZE, AUDIO_EXTENSIONS, "请先选择音频文件", "音频文件不能超过 100MB");
        if (coverFile != null && !coverFile.isEmpty()) {
            validateFile(coverFile, MAX_COVER_SIZE, COVER_EXTENSIONS, "", "封面图片不能超过 10MB");
        }

        Path audioPath = saveFile(audioFile, "music/audio", AUDIO_EXTENSIONS);
        Path coverPath = null;
        try {
            if (coverFile != null && !coverFile.isEmpty()) {
                coverPath = saveFile(coverFile, "music/covers", COVER_EXTENSIONS);
            }
            Long id = musicRepository.insert(
                    normalizedTitle,
                    normalizedArtist,
                    normalizedAlbum,
                    toPublicUrl(audioPath),
                    coverPath == null ? null : toPublicUrl(coverPath),
                    normalizedLyrics,
                    durationSeconds,
                    sortOrder == null ? 0 : sortOrder,
                    audioFile.getSize());
            return musicRepository.findById(id).orElseThrow(() -> new ApiException("音乐上传后读取失败"));
        } catch (RuntimeException exception) {
            deleteFile(audioPath);
            deleteFile(coverPath);
            throw exception;
        }
    }

    public MusicTrack update(Long id, UpdateMusicTrackRequest request) {
        validateDuration(request.durationSeconds());
        if (musicRepository.update(id, request) == 0) {
            throw new ApiException("音乐不存在");
        }
        return musicRepository.findById(id).orElseThrow(() -> new ApiException("音乐更新失败"));
    }

    @Transactional
    public void delete(Long id) {
        MusicTrack track = musicRepository.findById(id).orElseThrow(() -> new ApiException("音乐不存在"));
        musicRepository.delete(id);
        deletePublicFile(track.audioUrl());
        deletePublicFile(track.coverUrl());
    }

    private void validateFile(MultipartFile file, long maxSize, Set<String> extensions, String emptyMessage, String sizeMessage) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(emptyMessage);
        }
        if (file.getSize() > maxSize) {
            throw new ApiException(sizeMessage);
        }
        String extension = extensionOf(file.getOriginalFilename());
        if (!extensions.contains(extension)) {
            throw new ApiException("不支持的文件格式：" + extension);
        }
    }

    private Path saveFile(MultipartFile file, String category, Set<String> extensions) {
        String extension = extensionOf(file.getOriginalFilename());
        if (!extensions.contains(extension)) {
            throw new ApiException("不支持的文件格式：" + extension);
        }
        Path directory = uploadDir.resolve(category).resolve(LocalDateTime.now().format(DIRECTORY_FORMATTER)).normalize();
        Path target = directory.resolve(UUID.randomUUID() + extension).normalize();
        if (!target.startsWith(uploadDir)) {
            throw new ApiException("上传路径非法");
        }
        try {
            Files.createDirectories(directory);
            file.transferTo(target);
            return target;
        } catch (IOException exception) {
            throw new ApiException("文件保存失败，请稍后重试");
        }
    }

    private String extensionOf(String filename) {
        if (!StringUtils.hasText(filename)) {
            return "";
        }
        String safeName = Path.of(filename).getFileName().toString();
        int dot = safeName.lastIndexOf('.');
        return dot < 0 ? "" : safeName.substring(dot).toLowerCase(Locale.ROOT);
    }

    private String toPublicUrl(Path path) {
        return "/uploads/" + uploadDir.relativize(path).toString().replace('\\', '/');
    }

    private void deletePublicFile(String url) {
        if (!StringUtils.hasText(url) || !url.startsWith("/uploads/")) {
            return;
        }
        Path target = uploadDir.resolve(url.substring("/uploads/".length())).normalize();
        if (target.startsWith(uploadDir)) {
            deleteFile(target);
        }
    }

    private void deleteFile(Path path) {
        if (path == null) {
            return;
        }
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
        }
    }

    private String requiredText(String value, String message, int maxLength) {
        if (!StringUtils.hasText(value)) {
            throw new ApiException(message);
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new ApiException(message.replace("不能为空", "不能超过 " + maxLength + " 个字符"));
        }
        return normalized;
    }

    private String optionalText(String value, int maxLength, String message) {
        String normalized = value == null ? "" : value.trim();
        if (normalized.length() > maxLength) {
            throw new ApiException(message);
        }
        return normalized;
    }

    private void validateDuration(Integer durationSeconds) {
        if (durationSeconds != null && (durationSeconds < 0 || durationSeconds > 86400)) {
            throw new ApiException("歌曲时长必须在 0 到 86400 秒之间");
        }
    }
}
