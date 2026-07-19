package com.companion.server.membership;

import com.companion.server.api.ApiException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class MembershipService {

    public static final List<String> FREE_ENTITLEMENTS = List.of("COMMUNITY_BASE", "PET_BASIC", "GAME_RANKING");
    private final MembershipRepository repository;
    private final ObjectMapper objectMapper;

    public MembershipService(MembershipRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    public List<MembershipPlan> listPlans() {
        return repository.listEnabledPlans().stream().map(this::toPlan).toList();
    }

    public MembershipOverview getOverview(Long userId) {
        return repository.findActiveByUserId(userId, LocalDateTime.now())
                .map(active -> {
                    MembershipPlan plan = toPlan(active.plan());
                    return new MembershipOverview(plan.planCode(), plan.displayName(), false,
                            active.startTime(), active.endTime(), mergeEntitlements(plan.entitlements()));
                })
                .orElseGet(() -> new MembershipOverview("FREE", "基础伙伴", true,
                        null, null, FREE_ENTITLEMENTS));
    }

    public boolean hasEntitlement(Long userId, String entitlement) {
        return getOverview(userId).entitlements().contains(normalizeEntitlement(entitlement));
    }

    public void requireEntitlement(Long userId, String entitlement) {
        if (!hasEntitlement(userId, entitlement)) {
            throw new ApiException("当前会员方案不包含此项能力");
        }
    }

    private MembershipPlan toPlan(MembershipRepository.PlanRow row) {
        return new MembershipPlan(row.id(), row.planCode(), row.displayName(), row.description(),
                row.durationDays(), readEntitlements(row.entitlements()), row.sortOrder());
    }

    private List<String> readEntitlements(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {}).stream()
                    .map(this::normalizeEntitlement).distinct().toList();
        } catch (Exception exception) {
            throw new ApiException("会员权益配置格式错误");
        }
    }

    private List<String> mergeEntitlements(List<String> planEntitlements) {
        Set<String> merged = new LinkedHashSet<>(FREE_ENTITLEMENTS);
        merged.addAll(planEntitlements);
        return List.copyOf(merged);
    }

    private String normalizeEntitlement(String entitlement) {
        return entitlement == null ? "" : entitlement.trim().toUpperCase();
    }
}
