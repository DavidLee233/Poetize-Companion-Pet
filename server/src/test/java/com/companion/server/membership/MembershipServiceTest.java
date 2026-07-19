package com.companion.server.membership;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MembershipServiceTest {

    private MembershipRepository repository;
    private MembershipService service;

    @BeforeEach
    void setUp() {
        repository = mock(MembershipRepository.class);
        service = new MembershipService(repository, new ObjectMapper());
    }

    @Test
    void returnsBackendControlledFreeEntitlementsWithoutActiveMembership() {
        when(repository.findActiveByUserId(any(), any())).thenReturn(Optional.empty());

        MembershipOverview overview = service.getOverview(3L);

        assertTrue(overview.free());
        assertEquals("FREE", overview.planCode());
        assertTrue(overview.entitlements().contains("PET_BASIC"));
        assertFalse(overview.entitlements().contains("PET_ADVANCED"));
    }

    @Test
    void mergesBaseAndPlanEntitlementsForActiveMembership() {
        LocalDateTime now = LocalDateTime.now();
        MembershipRepository.PlanRow plan = new MembershipRepository.PlanRow(
                1L, "COMPANION_MONTHLY", "陪伴会员", "", 30,
                "[\"PET_ADVANCED\",\"PROFILE_BADGE\"]", 10);
        when(repository.findActiveByUserId(any(), any())).thenReturn(Optional.of(
                new MembershipRepository.ActiveMembershipRow(plan, now.minusDays(1), now.plusDays(29))));

        MembershipOverview overview = service.getOverview(3L);

        assertFalse(overview.free());
        assertTrue(overview.entitlements().contains("PET_BASIC"));
        assertTrue(overview.entitlements().contains("PET_ADVANCED"));
    }
}
