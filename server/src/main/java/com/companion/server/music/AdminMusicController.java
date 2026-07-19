package com.companion.server.music;

import com.companion.server.api.ApiResponse;
import com.companion.server.auth.RequireAdmin;
import com.companion.server.common.PageResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RequireAdmin
@RestController
@RequestMapping("/api/admin/music")
public class AdminMusicController {

    private final MusicService musicService;

    public AdminMusicController(MusicService musicService) {
        this.musicService = musicService;
    }

    @GetMapping
    public ApiResponse<PageResponse<MusicTrack>> list(
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size,
            @RequestParam(value = "search", required = false) String search) {
        return ApiResponse.ok(musicService.listAdmin(page, size, search));
    }

    @PostMapping(consumes = "multipart/form-data")
    public ApiResponse<MusicTrack> upload(
            @RequestParam("audioFile") MultipartFile audioFile,
            @RequestParam(value = "coverFile", required = false) MultipartFile coverFile,
            @RequestParam("title") String title,
            @RequestParam("artist") String artist,
            @RequestParam(value = "album", required = false) String album,
            @RequestParam(value = "lyrics", required = false) String lyrics,
            @RequestParam(value = "durationSeconds", required = false) Integer durationSeconds,
            @RequestParam(value = "sortOrder", required = false) Integer sortOrder) {
        return ApiResponse.ok(musicService.upload(
                audioFile, coverFile, title, artist, album, lyrics, durationSeconds, sortOrder));
    }

    @PutMapping("/{id}")
    public ApiResponse<MusicTrack> update(
            @PathVariable("id") Long id,
            @Valid @RequestBody UpdateMusicTrackRequest request) {
        return ApiResponse.ok(musicService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable("id") Long id) {
        musicService.delete(id);
        return ApiResponse.ok();
    }
}
