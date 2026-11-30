package ru.practicum.shareit.util;

import org.springframework.data.domain.PageRequest;

import java.util.List;

public final class PageRequestUtils {

    private static final String INVALID_PAGINATION_MESSAGE = "Параметры пагинации заданы некорректно";

    private PageRequestUtils() {
    }

    public static PageRequest of(int from, int size) {
        validate(from, size);
        return PageRequest.of(from / size, size);
    }

    public static <T> List<T> slice(List<T> items, int from, int size) {
        validate(from, size);

        if (from >= items.size()) {
            return List.of();
        }

        int to = Math.min(items.size(), from + size);
        return items.subList(from, to);
    }

    private static void validate(int from, int size) {
        if (from < 0 || size < 1) {
            throw new IllegalArgumentException(INVALID_PAGINATION_MESSAGE);
        }
    }
}
