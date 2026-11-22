package fr.uge.cinelog.assistant.models;

import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.title.TitleFilter;
import fr.uge.cinelog.title.model.TitleType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SimilarTest {

    @Test
    void similarKeepsTitleAndFilter() {
        var filter = new TitleFilter(TitleType.SERIE, null, null, null, null);
        var similar = new Similar("Breaking Bad", filter);

        assertAll(
                () -> assertEquals("Breaking Bad", similar.title()),
                () -> assertEquals(filter, similar.filter()));
    }

    @Test
    void similarNullFilterBecomesNone() {
        assertEquals(TitleFilter.NONE, new Similar("Inception", null).filter());
    }

    @Test
    void similarNullTitleThrows() {
        assertThrows(NullPointerException.class, () -> new Similar(null, TitleFilter.NONE));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void similarBlankTitleThrows(String title) {
        var e = assertThrows(IllegalArgumentException.class, () -> new Similar(title, TitleFilter.NONE));

        assertEquals("title vide", e.getMessage());
    }
}
