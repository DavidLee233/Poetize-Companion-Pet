package com.companion.server.game;

import com.companion.server.api.ApiResponse;
import com.companion.server.auth.AuthContext;
import com.companion.server.auth.RequireLogin;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/app/games")
public class AppGameController {

    private final GameService service;

    public AppGameController(GameService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<List<GameConfig>> listGames() {
        return ApiResponse.ok(service.listPublicGames());
    }

    @GetMapping("/leaderboard")
    public ApiResponse<List<GameScore>> leaderboard(@RequestParam("gameCode") String gameCode,
                                                     @RequestParam(value = "size", required = false) Integer size) {
        return ApiResponse.ok(service.leaderboard(gameCode, size));
    }

    @RequireLogin
    @GetMapping("/me/scores")
    public ApiResponse<List<GameScore>> mine(@RequestParam("gameCode") String gameCode) {
        return ApiResponse.ok(service.listMine(AuthContext.getCurrentUserId(), gameCode));
    }

    @RequireLogin
    @PostMapping("/scores")
    public ApiResponse<GameScore> submit(@Valid @RequestBody SubmitGameScoreRequest request) {
        return ApiResponse.ok(service.submit(AuthContext.getCurrentUserId(), request));
    }
}
