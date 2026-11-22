package fr.uge.cinelog.assistant.models;

import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.title.TitleFilter;
import fr.uge.cinelog.title.model.TitleType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SearchTest {

    @Test
    void searchKeepsDescriptionAndFilter() {
        var filter = new TitleFilter(TitleType.MOVIE, "Horror", null, 1990, 1999);
        var search = new Search("a haunted house", filter);

        assertAll(
                () -> assertEquals("a haunted house", search.description()),
                () -> assertEquals(filter, search.filter()));
    }

    @Test
    void searchNullFilterBecomesNone() {
        assertEquals(TitleFilter.NONE, new Search("a haunted house", null).filter());
    }

    @Test
    void searchNullDescriptionThrows() {
        assertThrows(NullPointerException.class, () -> new Search(null, TitleFilter.NONE));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void searchBlankDescriptionThrows(String description) {
        var e = assertThrows(IllegalArgumentException.class, () -> new Search(description, TitleFilter.NONE));

        assertEquals("description vide", e.getMessage());
    }
}
