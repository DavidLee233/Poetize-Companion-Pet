package com.companion.server.game;

import com.companion.server.api.ApiResponse;
import com.companion.server.auth.RequireAdmin;
import com.companion.server.common.PageResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RequireAdmin
@RestController
@RequestMapping("/api/admin/games")
public class AdminGameController {

    private final GameService service;

    public AdminGameController(GameService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<List<GameConfig>> configs() {
        return ApiResponse.ok(service.listAdminGames());
    }

    @PutMapping("/{gameCode}")
    public ApiResponse<GameConfig> update(@PathVariable String gameCode,
                                           @Valid @RequestBody UpdateGameConfigRequest request) {
        return ApiResponse.ok(service.updateConfig(gameCode, request));
    }

    @GetMapping("/scores")
    public ApiResponse<PageResponse<GameScore>> scores(
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size,
            @RequestParam(value = "gameCode", required = false) String gameCode,
            @RequestParam(value = "search", required = false) String search) {
        return ApiResponse.ok(service.listAdminScores(page, size, gameCode, search));
    }

    @DeleteMapping("/scores/{id}")
    public ApiResponse<Void> deleteScore(@PathVariable Long id) {
        service.deleteScore(id);
        return ApiResponse.ok();
    }
}
