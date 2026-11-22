package fr.uge.cinelog.watchlist.model;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class WatchlistIdTest {

    @Test
    void keepsUserAndTitle() {
        var id = new WatchlistId(1L, 2L);
        assertAll(
                () -> assertEquals(1L, id.userId()),
                () -> assertEquals(2L, id.titleId()));
    }

    @Test
    void sameValuesAreEqual() {
        assertAll(
                () -> assertEquals(new WatchlistId(1L, 2L), new WatchlistId(1L, 2L)),
                () -> assertEquals(new WatchlistId(1L, 2L).hashCode(), new WatchlistId(1L, 2L).hashCode()));
    }

    @Test
    void differentValuesAreNotEqual() {
        assertAll(
                () -> assertNotEquals(new WatchlistId(1L, 2L), new WatchlistId(2L, 1L)),
                () -> assertNotEquals(new WatchlistId(1L, 2L), new WatchlistId(1L, 3L)));
    }
}
