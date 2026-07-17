package com.companion.server.category;

import java.util.List;

public record SortLabelBundle(
        List<SortItem> sorts,
        List<LabelItem> labels
) {
}
