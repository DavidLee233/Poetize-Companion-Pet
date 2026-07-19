package com.companion.server.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.companion.server.api.ApiException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GameServiceTest {

    private GameRepository repository;
    private GameService service;

    @BeforeEach
    void setUp() {
        repository = mock(GameRepository.class);
        service = new GameService(repository);
    }

    @Test
    void rejectsImpossibleScore() {
        when(repository.findConfig("FLAPPY")).thenReturn(Optional.of(config(true)));

        ApiException exception = assertThrows(ApiException.class,
                () -> service.submit(2L, new SubmitGameScoreRequest("flappy", 100, 5)));

        assertEquals("成绩与游戏时长不匹配，请重新开始游戏", exception.getMessage());
        verify(repository, never()).insertScore(2L, "FLAPPY", 100, 5);
    }

    @Test
    void rejectsDisabledGame() {
        when(repository.findConfig("FLAPPY")).thenReturn(Optional.of(config(false)));

        ApiException exception = assertThrows(ApiException.class,
                () -> service.leaderboard("flappy", 10));

        assertEquals("游戏当前暂未开放", exception.getMessage());
    }

    @Test
    void capsLeaderboardSize() {
        when(repository.findConfig("FLAPPY")).thenReturn(Optional.of(config(true)));
        when(repository.leaderboard("FLAPPY", 50)).thenReturn(java.util.List.of());

        service.leaderboard("flappy", 500);

        verify(repository).leaderboard("FLAPPY", 50);
    }

    @Test
    void keepsOnlyTheBestThreeScoresAfterSubmission() {
        when(repository.findConfig("FLAPPY")).thenReturn(Optional.of(config(true)));

        service.submit(2L, new SubmitGameScoreRequest("flappy", 40, 10));

        verify(repository).insertScore(2L, "FLAPPY", 40, 10);
        verify(repository).keepBestScores(2L, "FLAPPY", 3);
    }

    private GameConfig config(boolean enabled) {
        return new GameConfig("FLAPPY", "云端飞行", "说明", enabled, 42, 92, 3, 168);
    }
}
