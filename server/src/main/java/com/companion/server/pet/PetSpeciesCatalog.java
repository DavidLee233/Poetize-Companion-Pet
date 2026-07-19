package com.companion.server.pet;

import java.util.List;

public record PetSpeciesCatalog(
        int totalGameScore,
        boolean member,
        List<PetSpeciesView> species) {
}
