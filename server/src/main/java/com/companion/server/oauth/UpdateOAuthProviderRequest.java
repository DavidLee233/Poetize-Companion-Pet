package com.companion.server.oauth;

public record UpdateOAuthProviderRequest(
        boolean enabled,
        String clientId,
        String clientSecret,
        boolean clearClientSecret) {}
