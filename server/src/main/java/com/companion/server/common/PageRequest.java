package com.companion.server.common;

public record PageRequest(Integer page, Integer size) {

    public int normalizedPage() {
        return page == null || page < 1 ? 1 : page;
    }

    public int normalizedSize() {
        if (size == null || size < 1) {
            return 10;
        }
        return Math.min(size, 100);
    }

    public int offset() {
        return (normalizedPage() - 1) * normalizedSize();
    }
}
