package com.companion.server.pet;

public record PetSpeciesConfig(
        String speciesCode,
        String displayName,
        String description,
        Boolean enabled,
        Integer sortOrder,
        String unlockTier,
        Integer requiredScore,
        Boolean membershipOnly) {
}
