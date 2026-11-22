package fr.uge.cinelog.assistant.models;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RateTest {

    @ParameterizedTest
    @ValueSource(ints = {1, 3, 5})
    void rateBoundaryAccepted(int rating) {
        assertEquals(rating, new Rate("Titanic", rating).rating());
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 6})
    void rateOutOfRangeThrows(int rating) {
        var e = assertThrows(IllegalArgumentException.class, () -> new Rate("Titanic", rating));

        assertEquals("rating doit etre entre 1 et 5", e.getMessage());
    }

    @Test
    void rateNullTitleThrows() {
        assertThrows(NullPointerException.class, () -> new Rate(null, 4));
    }

    @Test
    void rateBlankTitleThrows() {
        var e = assertThrows(IllegalArgumentException.class, () -> new Rate("  ", 4));

        assertEquals("title vide", e.getMessage());
    }
}
