package com.companion.server.oauth;

import com.companion.server.user.UserAuthView;

public record OAuthResultView(
        String status,
        String provider,
        String providerName,
        String suggestedUsername,
        String suggestedEmail,
        String avatar,
        String message,
        UserAuthView authentication) {}
