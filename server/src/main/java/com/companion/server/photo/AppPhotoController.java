package com.companion.server.photo;

import com.companion.server.api.ApiResponse;
import com.companion.server.auth.AuthContext;
import com.companion.server.common.PageResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/app/photos")
public class AppPhotoController {

    private final PhotoWallService photoWallService;

    public AppPhotoController(PhotoWallService photoWallService) {
        this.photoWallService = photoWallService;
    }

    @GetMapping
    public ApiResponse<PageResponse<PhotoWallItem>> listPublic(
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        return ApiResponse.ok(photoWallService.listPublic(page, size, AuthContext.getCurrentUserId()));
    }

    @GetMapping("/{id}")
    public ApiResponse<PhotoWallItem> getPublic(@PathVariable Long id) {
        return ApiResponse.ok(photoWallService.getPublic(id, AuthContext.getCurrentUserId()));
    }
}
