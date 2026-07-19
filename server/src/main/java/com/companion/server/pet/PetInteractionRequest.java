package com.companion.server.pet;

import jakarta.validation.constraints.NotBlank;

public record PetInteractionRequest(@NotBlank(message = "互动类型不能为空") String interactionType) {
}
