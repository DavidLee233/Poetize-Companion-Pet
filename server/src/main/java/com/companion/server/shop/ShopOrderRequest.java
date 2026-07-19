package com.companion.server.shop;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.Map;

public record ShopOrderRequest(
        @NotNull Long productId,
        @Min(1) int quantity,
        @NotNull Long paymentMethodId,
        Long preselectedCardId,
        String couponCode,
        @NotBlank String contact,
        String queryPassword,
        Long promoterUserId,
        Map<String, Object> widgets) {
}
