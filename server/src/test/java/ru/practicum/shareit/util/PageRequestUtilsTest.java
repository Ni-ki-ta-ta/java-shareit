package ru.practicum.shareit.util;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PageRequestUtilsTest {

    @Test
    void ofShouldCalculatePageNumber() {
        PageRequest first = PageRequestUtils.of(0, 10);
        PageRequest second = PageRequestUtils.of(20, 10);

        assertEquals(0, first.getPageNumber());
        assertEquals(10, first.getPageSize());
        assertEquals(2, second.getPageNumber());
    }

    @Test
    void ofShouldRejectNegativeFrom() {
        assertThrows(IllegalArgumentException.class, () -> PageRequestUtils.of(-1, 10));
    }

    @Test
    void ofShouldRejectNonPositiveSize() {
        assertThrows(IllegalArgumentException.class, () -> PageRequestUtils.of(0, 0));
    }

    @Test
    void sliceShouldReturnRequestedRange() {
        List<Integer> items = List.of(1, 2, 3, 4, 5);

        assertEquals(List.of(2, 3), PageRequestUtils.slice(items, 1, 2));
        assertEquals(List.of(4, 5), PageRequestUtils.slice(items, 3, 10));
    }

    @Test
    void sliceShouldReturnEmptyListWhenFromIsOutOfBounds() {
        assertTrue(PageRequestUtils.slice(List.of(1, 2), 5, 10).isEmpty());
    }

    @Test
    void sliceShouldRejectInvalidPagination() {
        assertThrows(IllegalArgumentException.class,
                () -> PageRequestUtils.slice(List.of(1), -1, 10));
        assertThrows(IllegalArgumentException.class,
                () -> PageRequestUtils.slice(List.of(1), 0, -10));
    }
}
