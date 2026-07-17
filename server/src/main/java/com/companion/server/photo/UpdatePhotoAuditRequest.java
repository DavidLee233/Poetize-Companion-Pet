package com.companion.server.photo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UpdatePhotoAuditRequest(
        @NotBlank(message = "审核状态不能为空") String auditStatus,
        @NotNull(message = "展示状态不能为空") Boolean visibleStatus
) {
}
