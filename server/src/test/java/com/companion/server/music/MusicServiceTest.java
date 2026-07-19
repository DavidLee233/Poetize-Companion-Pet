package com.companion.server.music;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.companion.server.api.ApiException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

class MusicServiceTest {

    private MusicRepository musicRepository;
    private MusicService musicService;

    @BeforeEach
    void setUp() {
        musicRepository = mock(MusicRepository.class);
        musicService = new MusicService(musicRepository, "./target/test-music-uploads");
    }

    @Test
    void publicListComesFromEnabledRepositoryQuery() {
        when(musicRepository.listPublic()).thenReturn(List.of());

        assertEquals(List.of(), musicService.listPublic());

        verify(musicRepository).listPublic();
    }

    @Test
    void rejectsUnsupportedAudioExtensionBeforeSaving() {
        MockMultipartFile file = new MockMultipartFile(
                "audioFile", "track.exe", "application/octet-stream", new byte[]{1, 2, 3});

        ApiException exception = assertThrows(
                ApiException.class,
                () -> musicService.upload(file, null, "测试歌曲", "测试歌手", "", "", 60, 0));

        assertEquals("不支持的文件格式：.exe", exception.getMessage());
        verify(musicRepository, never()).insert(
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.anyLong());
    }

    @Test
    void reportsMissingTrackDuringUpdate() {
        UpdateMusicTrackRequest request = new UpdateMusicTrackRequest("歌名", "歌手", "专辑", "[00:00.00]歌词", 120, 1, true);
        when(musicRepository.update(7L, request)).thenReturn(0);

        ApiException exception = assertThrows(ApiException.class, () -> musicService.update(7L, request));

        assertEquals("音乐不存在", exception.getMessage());
    }
}
