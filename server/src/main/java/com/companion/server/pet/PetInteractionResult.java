package com.companion.server.pet;

public record PetInteractionResult(PetProfile profile, String message, int experienceGained) {
}
