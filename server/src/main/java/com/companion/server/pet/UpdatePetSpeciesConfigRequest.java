package com.companion.server.pet;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdatePetSpeciesConfigRequest(
        @NotBlank(message = "物种名称不能为空") @Size(max = 64, message = "物种名称不能超过 64 个字符") String displayName,
        @Size(max = 255, message = "物种说明不能超过 255 个字符") String description,
        @NotNull(message = "启用状态不能为空") Boolean enabled,
        @NotNull(message = "排序值不能为空") Integer sortOrder,
        @NotBlank(message = "解锁档位不能为空")
        @Pattern(regexp = "BASIC|INTERMEDIATE|ADVANCED|PREMIUM", message = "解锁档位不正确") String unlockTier,
        @NotNull(message = "所需积分不能为空") @Min(value = 0, message = "所需积分不能小于 0") Integer requiredScore,
        @NotNull(message = "会员专属状态不能为空") Boolean membershipOnly) {
}
