package com.companion.server.pet;

import com.companion.server.api.ApiResponse;
import com.companion.server.auth.AuthContext;
import com.companion.server.auth.RequireLogin;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/app/pets")
public class AppPetController {

    private final PetService petService;

    public AppPetController(PetService petService) {
        this.petService = petService;
    }

    @GetMapping("/species")
    public ApiResponse<PetSpeciesCatalog> listSpecies() {
        return ApiResponse.ok(petService.listPublicSpecies(AuthContext.getCurrentUserId()));
    }

    @RequireLogin
    @GetMapping("/me")
    public ApiResponse<PetProfile> getMine() {
        return ApiResponse.ok(petService.getOrCreate(AuthContext.getCurrentUserId()));
    }

    @RequireLogin
    @PutMapping("/me")
    public ApiResponse<PetProfile> updateMine(@Valid @RequestBody UpdatePetProfileRequest request) {
        return ApiResponse.ok(petService.updateProfile(AuthContext.getCurrentUserId(), request));
    }

    @RequireLogin
    @PostMapping("/species/{code}/redeem")
    public ApiResponse<PetSpeciesView> redeemSpecies(@PathVariable String code) {
        return ApiResponse.ok(petService.redeemSpecies(AuthContext.getCurrentUserId(), code));
    }

    @RequireLogin
    @PostMapping("/me/interactions")
    public ApiResponse<PetInteractionResult> interact(@Valid @RequestBody PetInteractionRequest request) {
        return ApiResponse.ok(petService.interact(AuthContext.getCurrentUserId(), request));
    }

    @RequireLogin
    @PostMapping("/me/daily-care")
    public ApiResponse<PetInteractionResult> dailyCare() {
        return ApiResponse.ok(petService.dailyCare(AuthContext.getCurrentUserId()));
    }
}
