package com.companion.server.photo;

import com.companion.server.api.ApiException;
import com.companion.server.common.PageRequest;
import com.companion.server.common.PageResponse;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class PhotoWallService {

    private static final long MAX_FILE_SIZE = 10L * 1024 * 1024;
    private static final DateTimeFormatter DIRECTORY_FORMATTER = DateTimeFormatter.ofPattern("yyyyMM");

    private final PhotoWallRepository photoWallRepository;
    private final Path uploadDir;

    public PhotoWallService(
            PhotoWallRepository photoWallRepository,
            @Value("${app.upload-dir:./uploads}") String uploadDir) {
        this.photoWallRepository = photoWallRepository;
        this.uploadDir = Path.of(uploadDir).toAbsolutePath().normalize();
    }

    public PageResponse<PhotoWallItem> listPublic(Integer page, Integer size, Long currentUserId) {
        PageResponse<PhotoWallEntity> data = photoWallRepository.listPublic(new PageRequest(page, size));
        return new PageResponse<>(
                data.page(),
                data.size(),
                data.total(),
                data.records().stream().map(item -> toView(item, currentUserId)).toList());
    }

    public List<PhotoWallItem> listMine(Long userId) {
        return photoWallRepository.listMine(userId).stream().map(item -> toView(item, userId)).toList();
    }

    public PhotoWallItem upload(Long userId, MultipartFile file, String description) {
        if (file == null || file.isEmpty()) {
            throw new ApiException("请先选择一张图片");
        }
        if (!StringUtils.hasText(file.getContentType()) || !file.getContentType().toLowerCase(Locale.ROOT).startsWith("image/")) {
            throw new ApiException("仅支持上传图片文件");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new ApiException("图片不能超过 10MB");
        }
        String sanitizedDescription = description == null ? "" : description.trim();
        if (sanitizedDescription.length() > 500) {
            throw new ApiException("图片说明不能超过 500 个字符");
        }
        String originalName = StringUtils.hasText(file.getOriginalFilename()) ? Path.of(file.getOriginalFilename()).getFileName().toString() : "photo";
        String extension = detectExtension(originalName, file.getContentType());
        String directory = "photos/" + LocalDateTime.now().format(DIRECTORY_FORMATTER);
        Path targetDirectory = uploadDir.resolve(directory);
        Path targetFile = targetDirectory.resolve(UUID.randomUUID() + extension).normalize();
        if (!targetFile.startsWith(uploadDir)) {
            throw new ApiException("上传路径非法");
        }
        try {
            Files.createDirectories(targetDirectory);
            file.transferTo(targetFile);
        } catch (IOException exception) {
            throw new ApiException("图片保存失败，请稍后重试");
        }
        String photoUrl = "/uploads/" + uploadDir.relativize(targetFile).toString().replace('\\', '/');
        Long id = photoWallRepository.insert(userId, originalName, photoUrl, sanitizedDescription, file.getSize());
        return photoWallRepository.findById(id)
                .map(item -> toView(item, userId))
                .orElseThrow(() -> new ApiException("图片上传后读取失败"));
    }

    public void deleteOwnPhoto(Long id, Long userId) {
        PhotoWallEntity entity = photoWallRepository.findById(id).orElseThrow(() -> new ApiException("照片不存在"));
        if (!entity.userId().equals(userId)) {
            throw new ApiException("只能删除自己的照片");
        }
        deletePhoto(entity);
    }

    public PageResponse<PhotoWallItem> listAdmin(Integer page, Integer size, String auditStatus, String search) {
        String normalizedStatus = normalizeAuditStatus(auditStatus, true);
        PageResponse<PhotoWallEntity> data = photoWallRepository.listAdmin(new PageRequest(page, size), normalizedStatus, StringUtils.hasText(search) ? search.trim() : null);
        return new PageResponse<>(
                data.page(),
                data.size(),
                data.total(),
                data.records().stream().map(item -> toView(item, null)).toList());
    }

    public PhotoWallItem updateAudit(Long id, UpdatePhotoAuditRequest request) {
        PhotoWallEntity entity = photoWallRepository.findById(id).orElseThrow(() -> new ApiException("照片不存在"));
        String auditStatus = normalizeAuditStatus(request.auditStatus(), false);
        photoWallRepository.updateAudit(entity.id(), auditStatus, Boolean.TRUE.equals(request.visibleStatus()));
        return photoWallRepository.findById(id)
                .map(item -> toView(item, null))
                .orElseThrow(() -> new ApiException("照片更新失败"));
    }

    public void deleteAdminPhoto(Long id) {
        PhotoWallEntity entity = photoWallRepository.findById(id).orElseThrow(() -> new ApiException("照片不存在"));
        deletePhoto(entity);
    }

    private void deletePhoto(PhotoWallEntity entity) {
        photoWallRepository.deleteById(entity.id());
        deletePhysicalFile(entity.photoUrl());
    }

    private void deletePhysicalFile(String photoUrl) {
        if (!StringUtils.hasText(photoUrl) || !photoUrl.startsWith("/uploads/")) {
            return;
        }
        Path target = uploadDir.resolve(photoUrl.substring("/uploads/".length())).normalize();
        if (!target.startsWith(uploadDir)) {
            return;
        }
        try {
            Files.deleteIfExists(target);
        } catch (IOException ignored) {
        }
    }

    private String detectExtension(String originalName, String contentType) {
        int dotIndex = originalName.lastIndexOf('.');
        if (dotIndex >= 0 && dotIndex < originalName.length() - 1) {
            String extension = originalName.substring(dotIndex).toLowerCase(Locale.ROOT);
            if (extension.length() <= 10) {
                return extension;
            }
        }
        return switch (contentType.toLowerCase(Locale.ROOT)) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/gif" -> ".gif";
            case "image/webp" -> ".webp";
            default -> ".jpg";
        };
    }

    private String normalizeAuditStatus(String auditStatus, boolean allowNull) {
        if (!StringUtils.hasText(auditStatus)) {
            if (allowNull) {
                return null;
            }
            throw new ApiException("审核状态不能为空");
        }
        String normalized = auditStatus.trim().toUpperCase(Locale.ROOT);
        if (!"PENDING".equals(normalized) && !"APPROVED".equals(normalized) && !"REJECTED".equals(normalized)) {
            throw new ApiException("审核状态仅支持 PENDING、APPROVED、REJECTED");
        }
        return normalized;
    }

    private PhotoWallItem toView(PhotoWallEntity entity, Long currentUserId) {
        return new PhotoWallItem(
                entity.id(),
                entity.userId(),
                entity.username(),
                entity.photoName(),
                entity.photoUrl(),
                entity.photoDescription(),
                entity.auditStatus(),
                entity.visibleStatus(),
                entity.fileSize(),
                entity.createTime(),
                currentUserId != null && currentUserId.equals(entity.userId()));
    }
}
