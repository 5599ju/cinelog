package fr.uge.cinelog.watchlist.model;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class WatchlistStatusTest {

    @Test
    void hasThreeStatusesInOrder() {
        assertArrayEquals(
                new WatchlistStatus[] {WatchlistStatus.TO_WATCH, WatchlistStatus.WATCHING, WatchlistStatus.WATCHED},
                WatchlistStatus.values());
    }

    @ParameterizedTest
    @EnumSource(WatchlistStatus.class)
    void nameGivesBackTheStatus(WatchlistStatus status) {
        assertEquals(status, WatchlistStatus.valueOf(status.name()));
    }

    @Test
    void unknownNameThrows() {
        assertThrows(IllegalArgumentException.class, () -> WatchlistStatus.valueOf("SEEN"));
    }
}
