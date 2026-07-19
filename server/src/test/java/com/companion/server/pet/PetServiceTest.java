package com.companion.server.pet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.companion.server.api.ApiException;
import com.companion.server.game.GameRepository;
import com.companion.server.membership.MembershipOverview;
import com.companion.server.membership.MembershipService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PetServiceTest {

    private PetRepository repository;
    private PetService service;
    private GameRepository gameRepository;
    private MembershipService membershipService;

    @BeforeEach
    void setUp() {
        repository = mock(PetRepository.class);
        gameRepository = mock(GameRepository.class);
        membershipService = mock(MembershipService.class);
        when(membershipService.getOverview(any())).thenReturn(
                new MembershipOverview("FREE", "基础伙伴", true, null, null, List.of("PET_BASIC")));
        service = new PetService(repository, gameRepository, membershipService);
    }

    @Test
    void preventsPlayWhenEnergyIsTooLow() {
        when(repository.findByUserId(2L)).thenReturn(Optional.of(profile(5, null)));

        ApiException exception = assertThrows(
                ApiException.class,
                () -> service.interact(2L, new PetInteractionRequest("PLAY")));

        assertEquals("宠物太累了，先让它休息一下吧", exception.getMessage());
        verify(repository, never()).updateState(
                eq(2L), anyInt(), anyInt(), anyInt(), anyInt(), anyInt(), nullable(LocalDate.class), any(LocalDateTime.class));
    }

    @Test
    void dailyCareCanOnlyBeClaimedOncePerDay() {
        when(repository.findByUserId(2L)).thenReturn(Optional.of(profile(80, LocalDate.now())));

        ApiException exception = assertThrows(ApiException.class, () -> service.dailyCare(2L));

        assertEquals("今天已经完成过每日照料了", exception.getMessage());
    }

    @Test
    void feedingAddsExperienceAndHunger() {
        PetProfile before = profile(80, null);
        PetProfile after = new PetProfile(
                1L, 2L, "小伙伴", "CAT", 1, 5, 83, 90, 82,
                null, LocalDateTime.now(), before.createTime(), LocalDateTime.now());
        when(repository.findByUserId(2L)).thenReturn(Optional.of(before), Optional.of(after));

        PetInteractionResult result = service.interact(2L, new PetInteractionRequest("FEED"));

        assertEquals(5, result.experienceGained());
        assertEquals(90, result.profile().hunger());
        verify(repository).updateState(
                eq(2L), eq(5), eq(1), eq(83), eq(90), eq(82), isNull(), any(LocalDateTime.class));
    }

    @Test
    void redeemsEligibleAdvancedPetWithoutChangingGameScores() {
        PetSpeciesConfig slime = species("SLIME", "ADVANCED", 1200, false);
        when(repository.findEnabledSpecies("SLIME")).thenReturn(Optional.of(slime));
        when(repository.isSpeciesRedeemed(2L, "SLIME")).thenReturn(false);
        when(gameRepository.totalBestScore(2L)).thenReturn(1350);

        PetSpeciesView result = service.redeemSpecies(2L, "slime");

        assertEquals(true, result.unlocked());
        verify(repository).redeemSpecies(2L, "SLIME", 1350);
        verify(gameRepository, never()).deleteScore(any());
    }

    @Test
    void premiumPetCannotBeRedeemedWithGameScore() {
        PetSpeciesConfig phoenix = species("PHOENIX", "PREMIUM", 0, true);
        when(repository.findEnabledSpecies("PHOENIX")).thenReturn(Optional.of(phoenix));
        when(repository.isSpeciesRedeemed(2L, "PHOENIX")).thenReturn(false);
        when(gameRepository.totalBestScore(2L)).thenReturn(9999);

        ApiException exception = assertThrows(ApiException.class, () -> service.redeemSpecies(2L, "PHOENIX"));

        assertEquals("该宠物为会员专属，无法使用游戏积分兑换", exception.getMessage());
        verify(repository, never()).redeemSpecies(any(), any(), anyInt());
    }

    @Test
    void activeMemberCanAdoptPremiumPetDirectly() {
        PetProfile before = profile(80, null);
        when(repository.findByUserId(2L)).thenReturn(Optional.of(before), Optional.of(before));
        when(repository.findEnabledSpecies("UNICORN")).thenReturn(Optional.of(species("UNICORN", "PREMIUM", 0, true)));
        when(repository.isSpeciesRedeemed(2L, "UNICORN")).thenReturn(false);
        when(membershipService.getOverview(2L)).thenReturn(
                new MembershipOverview("COMPANION_MONTHLY", "陪伴会员", false, LocalDateTime.now(), LocalDateTime.now().plusDays(1), List.of("PET_ADVANCED")));

        service.updateProfile(2L, new UpdatePetProfileRequest("月光", "UNICORN"));

        verify(repository).updateProfile(2L, "月光", "UNICORN");
    }

    private PetSpeciesConfig species(String code, String tier, int score, boolean memberOnly) {
        return new PetSpeciesConfig(code, code, "", true, 10, tier, score, memberOnly);
    }

    private PetProfile profile(int energy, LocalDate dailyDate) {
        LocalDateTime now = LocalDateTime.now();
        return new PetProfile(1L, 2L, "小伙伴", "CAT", 1, 0, 80, 70, energy, dailyDate, null, now, now);
    }
}
