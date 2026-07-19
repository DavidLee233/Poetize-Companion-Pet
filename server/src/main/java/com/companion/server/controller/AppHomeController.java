package com.companion.server.controller;

import com.companion.server.api.ApiResponse;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/app")
public class AppHomeController {

    @GetMapping("/home")
    public ApiResponse<Map<String, Object>> home() {
        return ApiResponse.ok(Map.of(
                "project", "Companion",
                "modules", List.of("auth", "blog", "photos", "music", "pet", "games", "membership")));
    }
}
