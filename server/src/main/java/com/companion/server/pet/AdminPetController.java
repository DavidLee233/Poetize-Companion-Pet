package com.companion.server.pet;

import com.companion.server.api.ApiResponse;
import com.companion.server.auth.RequireAdmin;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RequireAdmin
@RestController
@RequestMapping("/api/admin/pets")
public class AdminPetController {

    private final PetService petService;

    public AdminPetController(PetService petService) {
        this.petService = petService;
    }

    @GetMapping("/species")
    public ApiResponse<List<PetSpeciesConfig>> listSpecies() {
        return ApiResponse.ok(petService.listAdminSpecies());
    }

    @PutMapping("/species/{code}")
    public ApiResponse<PetSpeciesConfig> updateSpecies(
            @PathVariable("code") String code,
            @Valid @RequestBody UpdatePetSpeciesConfigRequest request) {
        return ApiResponse.ok(petService.updateSpecies(code, request));
    }
}
