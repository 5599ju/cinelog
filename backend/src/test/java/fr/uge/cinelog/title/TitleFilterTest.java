package fr.uge.cinelog.title;

import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.title.model.TitleType;
import org.junit.jupiter.api.Test;

class TitleFilterTest {

    @Test
    void shortConstructorIsNotLesserKnown() {
        assertFalse(new TitleFilter(TitleType.MOVIE, "Romance", null, null, null).lesserKnown());
    }

    @Test
    void lesserKnownAloneIsNotEmpty() {
        assertAll(
                () -> assertTrue(TitleFilter.NONE.isEmpty()),
                () -> assertFalse(new TitleFilter(null, null, null, null, null, true).isEmpty()));
    }

    @Test
    void forLikedTitlesDropsTypeAndLesserKnown() {
        var filter = new TitleFilter(TitleType.MOVIE, "Romance", "France", 2000, 2010, true);

        assertEquals(new TitleFilter(null, "Romance", "France", 2000, 2010, false), filter.forLikedTitles());
    }

    @Test
    void blankGenreBecomesNull() {
        assertNull(new TitleFilter(null, "  ", null, null, null).genre());
    }

    @Test
    void fromYearAfterToYearThrows() {
        assertThrows(IllegalArgumentException.class, () -> new TitleFilter(null, null, null, 2010, 2000));
    }
}
