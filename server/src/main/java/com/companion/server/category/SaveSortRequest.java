package com.companion.server.category;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record SaveSortRequest(
        @NotBlank(message = "分类名称不能为空") String sortName,
        @NotBlank(message = "分类描述不能为空") String sortDescription,
        @NotNull(message = "分类类型不能为空") Integer sortType,
        @NotNull(message = "分类优先级不能为空") Integer priority
) {
}
