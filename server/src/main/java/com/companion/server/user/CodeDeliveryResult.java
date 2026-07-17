package com.companion.server.user;

public record CodeDeliveryResult(
        String scene,
        String type,
        String place,
        String debugCode,
        long expiresInSeconds
) {
}
