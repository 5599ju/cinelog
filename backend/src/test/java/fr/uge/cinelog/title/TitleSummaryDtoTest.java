package fr.uge.cinelog.title;

import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.title.model.Title;
import fr.uge.cinelog.title.model.TitleType;
import org.junit.jupiter.api.Test;

class TitleSummaryDtoTest {

    @Test
    void keepsAllFields() {
        var dto = new TitleSummaryDto(1L, "Inception", TitleType.MOVIE, 2010, 8.8, 2_600_000L, "poster.jpg");
        assertAll(
                () -> assertEquals(1L, dto.id()),
                () -> assertEquals("Inception", dto.title()),
                () -> assertEquals(TitleType.MOVIE, dto.type()),
                () -> assertEquals(2010, dto.releaseYear()),
                () -> assertEquals(8.8, dto.imdbRating()),
                () -> assertEquals(2_600_000L, dto.imdbVotes()),
                () -> assertEquals("poster.jpg", dto.posterUrl()));
    }

    @Test
    void fromEmptyTitleHasNullFields() {
        var dto = TitleSummaryDto.from(new Title());
        assertAll(
                () -> assertNull(dto.id()),
                () -> assertNull(dto.title()),
                () -> assertNull(dto.type()));
    }

    @Test
    void fromNullThrowsNullPointer() {
        assertThrows(NullPointerException.class, () -> TitleSummaryDto.from(null));
    }
}
