package fr.uge.cinelog.assistant.models;

import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.watchlist.model.WatchlistStatus;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AddTest {

    @Test
    void addKeepsTitleStatusAndDate() {
        var add = new Add("Dune", WatchlistStatus.WATCHED, LocalDate.of(2026, 11, 19));

        assertAll(
                () -> assertEquals("Dune", add.title()),
                () -> assertEquals(WatchlistStatus.WATCHED, add.status()),
                () -> assertEquals(LocalDate.of(2026, 11, 19), add.watchedAt()));
    }

    @Test
    void addStripsTitle() {
        assertEquals("Dune", new Add("  Dune  ", WatchlistStatus.TO_WATCH, null).title());
    }

    @Test
    void addNullStatusBecomesToWatch() {
        assertEquals(WatchlistStatus.TO_WATCH, new Add("Dune", null, null).status());
    }

    @Test
    void addNullTitleThrows() {
        assertThrows(NullPointerException.class, () -> new Add(null, WatchlistStatus.TO_WATCH, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void addBlankTitleThrows(String title) {
        var e = assertThrows(IllegalArgumentException.class, () -> new Add(title, WatchlistStatus.TO_WATCH, null));

        assertEquals("title vide", e.getMessage());
    }
}
