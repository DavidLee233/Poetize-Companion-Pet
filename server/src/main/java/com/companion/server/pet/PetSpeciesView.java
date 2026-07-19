package com.companion.server.pet;

public record PetSpeciesView(
        String speciesCode,
        String displayName,
        String description,
        Integer sortOrder,
        String unlockTier,
        Integer requiredScore,
        Boolean membershipOnly,
        Boolean unlocked,
        Boolean redeemable,
        Boolean redeemed,
        String unlockHint) {
}
