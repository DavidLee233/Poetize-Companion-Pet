package com.companion.server.membership;

import java.util.List;

public record MembershipPlan(
        Long id,
        String planCode,
        String displayName,
        String description,
        Integer durationDays,
        List<String> entitlements,
        Integer sortOrder
) {
}
