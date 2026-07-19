package com.companion.server.oauth;

public record OAuthProviderConfig(OAuthProvider provider, boolean enabled, String clientId, String clientSecret) {}
