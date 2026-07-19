package com.companion.server.music;

import com.companion.server.api.ApiResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/app/music")
public class AppMusicController {

    private final MusicService musicService;

    public AppMusicController(MusicService musicService) {
        this.musicService = musicService;
    }

    @GetMapping("/tracks")
    public ApiResponse<List<MusicTrack>> listTracks() {
        return ApiResponse.ok(musicService.listPublic());
    }
}
