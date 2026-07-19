package com.companion.server.pet;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdatePetProfileRequest(
        @NotBlank(message = "宠物名字不能为空") @Size(max = 32, message = "宠物名字不能超过 32 个字符") String petName,
        @NotBlank(message = "宠物形态不能为空") String speciesCode) {
}
