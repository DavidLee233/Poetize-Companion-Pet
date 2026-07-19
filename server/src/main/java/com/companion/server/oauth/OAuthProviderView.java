package com.companion.server.oauth;

import java.time.LocalDateTime;

public record OAuthProviderView(
        String provider,
        String displayName,
        boolean enabled,
        String clientId,
        boolean clientSecretConfigured,
        String callbackUrl,
        LocalDateTime updateTime) {}
