package fr.uge.cinelog.assistant.models;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RemoveTest {

    @Test
    void removeKeepsTitle() {
        assertEquals("Titanic", new Remove("Titanic").title());
    }

    @Test
    void removeNullTitleThrows() {
        assertThrows(NullPointerException.class, () -> new Remove(null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void removeBlankTitleThrows(String title) {
        var e = assertThrows(IllegalArgumentException.class, () -> new Remove(title));

        assertEquals("title vide", e.getMessage());
    }
}
