package com.companion.server.game;

import com.companion.server.api.ApiException;
import com.companion.server.common.PageRequest;
import com.companion.server.common.PageResponse;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GameService {

    private final GameRepository repository;

    public GameService(GameRepository repository) {
        this.repository = repository;
    }

    public List<GameConfig> listPublicGames() {
        return repository.listConfigs(true);
    }

    public List<GameConfig> listAdminGames() {
        return repository.listConfigs(false);
    }

    public List<GameScore> leaderboard(String gameCode, Integer size) {
        String code = normalize(gameCode);
        ensureGameExists(code, true);
        return repository.leaderboard(code, size == null ? 10 : Math.max(1, Math.min(size, 50)));
    }

    public List<GameScore> listMine(Long userId, String gameCode) {
        String code = normalize(gameCode);
        ensureGameExists(code, true);
        return repository.listMine(userId, code);
    }

    @Transactional
    public GameScore submit(Long userId, SubmitGameScoreRequest request) {
        String code = normalize(request.gameCode());
        ensureGameExists(code, true);
        if (request.score() > request.durationSeconds() * 5 + 10) {
            throw new ApiException("成绩与游戏时长不匹配，请重新开始游戏");
        }
        GameScore submitted = repository.insertScore(userId, code, request.score(), request.durationSeconds());
        repository.keepBestScores(userId, code, 3);
        return submitted;
    }

    public PageResponse<GameScore> listAdminScores(Integer page, Integer size, String gameCode, String search) {
        return repository.listAdmin(new PageRequest(page, size),
                gameCode == null || gameCode.isBlank() ? null : normalize(gameCode), search);
    }

    @Transactional
    public GameConfig updateConfig(String gameCode, UpdateGameConfigRequest request) {
        String code = normalize(gameCode);
        if (repository.updateConfig(code, request) == 0) {
            throw new ApiException("游戏配置不存在");
        }
        return repository.findConfig(code).orElseThrow(() -> new ApiException("游戏配置更新失败"));
    }

    public void deleteScore(Long id) {
        if (repository.deleteScore(id) == 0) {
            throw new ApiException("游戏成绩不存在");
        }
    }

    private void ensureGameExists(String code, boolean requireEnabled) {
        GameConfig config = repository.findConfig(code).orElseThrow(() -> new ApiException("游戏不存在"));
        if (requireEnabled && !config.enabled()) {
            throw new ApiException("游戏当前暂未开放");
        }
    }

    private String normalize(String gameCode) {
        return gameCode.trim().toUpperCase(Locale.ROOT);
    }
}
