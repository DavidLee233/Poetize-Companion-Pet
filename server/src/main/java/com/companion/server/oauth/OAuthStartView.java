package com.companion.server.oauth;

public record OAuthStartView(String provider, String state, String authorizationUrl) {}
