package fr.uge.cinelog.watchlist;

import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.watchlist.model.WatchlistStatus;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class WatchlistSnapshotTest {
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 23, 10, 0);

    @Test
    void absentHasNothing() {
        var snapshot = WatchlistSnapshot.absent(1);

        assertAll(
                () -> assertTrue(snapshot.isAbsent()),
                () -> assertNull(snapshot.rating()),
                () -> assertNull(snapshot.addedAt()));
    }

    @Test
    void invalidTitleIdThrows() {
        assertThrows(IllegalArgumentException.class, () -> WatchlistSnapshot.absent(0));
    }

    @Test
    void absentWithARatingOrADateThrows() {
        assertAll(
                () -> assertThrows(IllegalArgumentException.class,
                        () -> new WatchlistSnapshot(1, null, 4, null, null, null)),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> new WatchlistSnapshot(1, null, null, NOW, null, null)));
    }

    @Test
    void ratingOutOfRangeThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> new WatchlistSnapshot(1, WatchlistStatus.WATCHED, 6, NOW, NOW, NOW));
    }

    @Test
    void watchedWithoutRatingIsValid() {
        var snapshot = new WatchlistSnapshot(1, WatchlistStatus.WATCHED, null, NOW, NOW, null);

        assertFalse(snapshot.isAbsent());
    }
}
