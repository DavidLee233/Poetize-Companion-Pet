package com.companion.server.pet;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record PetProfile(
        Long id,
        Long userId,
        String petName,
        String speciesCode,
        Integer level,
        Integer experience,
        Integer mood,
        Integer hunger,
        Integer energy,
        LocalDate lastDailyCareDate,
        LocalDateTime lastInteractionTime,
        LocalDateTime createTime,
        LocalDateTime updateTime) {
}
