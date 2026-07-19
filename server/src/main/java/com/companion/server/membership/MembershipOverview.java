package com.companion.server.membership;

import java.time.LocalDateTime;
import java.util.List;

public record MembershipOverview(
        String planCode,
        String displayName,
        boolean free,
        LocalDateTime startTime,
        LocalDateTime endTime,
        List<String> entitlements
) {
}
