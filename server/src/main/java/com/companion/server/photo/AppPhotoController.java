package com.companion.server.photo;

import com.companion.server.api.ApiResponse;
import com.companion.server.auth.AuthContext;
import com.companion.server.auth.RequireLogin;
import com.companion.server.common.PageResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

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

    @RequireLogin
    @GetMapping("/mine")
    public ApiResponse<List<PhotoWallItem>> listMine() {
        return ApiResponse.ok(photoWallService.listMine(AuthContext.getCurrentUserId()));
    }

    @RequireLogin
    @PostMapping(consumes = "multipart/form-data")
    public ApiResponse<PhotoWallItem> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "description", required = false) String description) {
        return ApiResponse.ok(photoWallService.upload(AuthContext.getCurrentUserId(), file, description));
    }

    @RequireLogin
    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteOwn(@PathVariable("id") Long id) {
        photoWallService.deleteOwnPhoto(id, AuthContext.getCurrentUserId());
        return ApiResponse.ok();
    }
}
