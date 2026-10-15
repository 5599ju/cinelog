package fr.uge.cinelog.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class WatchlistTest {
	private static Watchlist entry(WatchlistStatus status) {
		return new Watchlist(new AppUser("julie"), new Title(), status);
	}

	@Test
	void newEntryHasStatusAndAddedAt() {
		var entry = entry(WatchlistStatus.TO_WATCH);
		assertEquals(WatchlistStatus.TO_WATCH, entry.getStatus());
		assertNotNull(entry.getAddedAt());
		assertNull(entry.getWatchedAt());
		assertNull(entry.getRating());
	}

	@Test
	void constructorRejectsNull() {
		assertThrows(NullPointerException.class, () -> new Watchlist(null, new Title(), WatchlistStatus.TO_WATCH));
		assertThrows(NullPointerException.class, () -> new Watchlist(new AppUser("julie"), null, WatchlistStatus.TO_WATCH));
		assertThrows(NullPointerException.class, () -> new Watchlist(new AppUser("julie"), new Title(), null));
	}

	@Test
	void changeStatusToWatchedSetsWatchedAt() {
		var entry = entry(WatchlistStatus.TO_WATCH);
		entry.changeStatus(WatchlistStatus.WATCHED);
		assertEquals(WatchlistStatus.WATCHED, entry.getStatus());
		assertNotNull(entry.getWatchedAt());
	}

	@Test
	void newWatchedEntryHasWatchedAt() {
		assertNotNull(entry(WatchlistStatus.WATCHED).getWatchedAt());
	}

	@Test
	void changeStatusKeepsExistingWatchedAt() {
		var entry = entry(WatchlistStatus.WATCHED);
		var first = entry.getWatchedAt();
		entry.changeStatus(WatchlistStatus.WATCHING);
		entry.changeStatus(WatchlistStatus.WATCHED);
		assertSame(first, entry.getWatchedAt());
	}

	@Test
	void changeStatusToWatchingDoesNotSetWatchedAt() {
		var entry = entry(WatchlistStatus.TO_WATCH);
		entry.changeStatus(WatchlistStatus.WATCHING);
		assertNull(entry.getWatchedAt());
	}

	@Test
	void changeStatusRejectsNull() {
		assertThrows(NullPointerException.class, () -> entry(WatchlistStatus.TO_WATCH).changeStatus(null));
	}

	@Test
	void rateWatchedEntry() {
		var entry = entry(WatchlistStatus.WATCHED);
		entry.rate(5);
		assertEquals(5, entry.getRating());
		assertNotNull(entry.getRatedAt());
	}

	@Test
	void rateRejectsOutOfRange() {
		var entry = entry(WatchlistStatus.WATCHED);
		assertThrows(IllegalArgumentException.class, () -> entry.rate(0));
		assertThrows(IllegalArgumentException.class, () -> entry.rate(6));
	}

	@Test
	void rateRejectsNotWatched() {
		assertThrows(IllegalStateException.class, () -> entry(WatchlistStatus.TO_WATCH).rate(3));
		assertThrows(IllegalStateException.class, () -> entry(WatchlistStatus.WATCHING).rate(3));
	}
}
