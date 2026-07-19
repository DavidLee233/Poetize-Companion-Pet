package com.companion.server.category;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record SaveLabelRequest(
        @NotNull(message = "分类 ID 不能为空") Long sortId,
        @NotBlank(message = "标签名称不能为空") String labelName,
        @NotBlank(message = "标签描述不能为空") String labelDescription
) {
}
