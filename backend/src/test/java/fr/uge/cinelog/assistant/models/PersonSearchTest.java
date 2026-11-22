package fr.uge.cinelog.assistant.models;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PersonSearchTest {

    @Test
    void personSearchStripsName() {
        assertEquals("Nolan", new PersonSearch("  Nolan ").name());
    }

    @Test
    void personSearchNullNameThrows() {
        assertThrows(NullPointerException.class, () -> new PersonSearch(null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void personSearchBlankNameThrows(String name) {
        var e = assertThrows(IllegalArgumentException.class, () -> new PersonSearch(name));

        assertEquals("name vide", e.getMessage());
    }
}
