package fr.uge.cinelog.watchlist;

import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.title.model.Title;
import fr.uge.cinelog.title.model.TitleType;
import fr.uge.cinelog.user.User;
import fr.uge.cinelog.watchlist.model.Watchlist;
import fr.uge.cinelog.watchlist.model.WatchlistStatus;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class WatchlistDtoTest {

    @Test
    void keepsAllFields() {
        var date = LocalDateTime.of(2026, 11, 22, 20, 0);
        var dto = new WatchlistDto(1L, "Inception", TitleType.MOVIE, 2010, null,
                WatchlistStatus.WATCHED, 5, date, date, date);
        assertAll(
                () -> assertEquals(1L, dto.titleId()),
                () -> assertEquals("Inception", dto.title()),
                () -> assertEquals(TitleType.MOVIE, dto.type()),
                () -> assertEquals(2010, dto.releaseYear()),
                () -> assertNull(dto.posterUrl()),
                () -> assertEquals(WatchlistStatus.WATCHED, dto.status()),
                () -> assertEquals(5, dto.rating()),
                () -> assertEquals(date, dto.addedAt()),
                () -> assertEquals(date, dto.watchedAt()),
                () -> assertEquals(date, dto.ratedAt()));
    }

    @Test
    void fromCopiesTheEntry() {
        var entry = new Watchlist(new User("bob"), new Title(), WatchlistStatus.WATCHED);
        entry.rate(4);

        var dto = WatchlistDto.from(entry);

        assertAll(
                () -> assertEquals(WatchlistStatus.WATCHED, dto.status()),
                () -> assertEquals(4, dto.rating()),
                () -> assertEquals(entry.getAddedAt(), dto.addedAt()),
                () -> assertEquals(entry.getWatchedAt(), dto.watchedAt()),
                () -> assertEquals(entry.getRatedAt(), dto.ratedAt()));
    }

    @Test
    void fromNullThrowsNullPointer() {
        assertThrows(NullPointerException.class, () -> WatchlistDto.from(null));
    }
}
