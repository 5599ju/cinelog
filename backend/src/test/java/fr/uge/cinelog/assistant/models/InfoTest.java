package fr.uge.cinelog.assistant.models;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class InfoTest {

    @Test
    void infoKeepsTitle() {
        assertEquals("Titanic", new Info("Titanic").title());
    }

    @Test
    void infoNullTitleThrows() {
        assertThrows(NullPointerException.class, () -> new Info(null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void infoBlankTitleThrows(String title) {
        var e = assertThrows(IllegalArgumentException.class, () -> new Info(title));

        assertEquals("title vide", e.getMessage());
    }
}
