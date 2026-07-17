package com.companion.server.category;

import java.util.List;

public record SortItem(
        Long id,
        String sortName,
        String sortDescription,
        Integer sortType,
        Integer priority,
        Integer countOfSort,
        List<LabelItem> labels
) {
}
