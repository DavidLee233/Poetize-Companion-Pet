package com.companion.server.category;

public record LabelItem(
        Long id,
        Long sortId,
        String labelName,
        String labelDescription,
        Integer countOfLabel
) {
}
