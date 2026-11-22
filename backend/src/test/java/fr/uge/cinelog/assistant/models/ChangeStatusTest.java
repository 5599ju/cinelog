package fr.uge.cinelog.assistant.models;

import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.watchlist.model.WatchlistStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ChangeStatusTest {

    @Test
    void changeStatusStripsTitle() {
        var change = new ChangeStatus(" Dune ", WatchlistStatus.WATCHING, null);

        assertAll(
                () -> assertEquals("Dune", change.title()),
                () -> assertEquals(WatchlistStatus.WATCHING, change.status()));
    }

    @Test
    void changeStatusNullStatusThrows() {
        assertThrows(NullPointerException.class, () -> new ChangeStatus("Dune", null, null));
    }

    @Test
    void changeStatusNullTitleThrows() {
        assertThrows(NullPointerException.class, () -> new ChangeStatus(null, WatchlistStatus.WATCHED, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void changeStatusBlankTitleThrows(String title) {
        var e = assertThrows(IllegalArgumentException.class,
                () -> new ChangeStatus(title, WatchlistStatus.WATCHED, null));

        assertEquals("title vide", e.getMessage());
    }
}
