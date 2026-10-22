package fr.uge.cinelog.watchlist.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class WatchlistStatusTest {

	@Test
	void hasThreeStatuses() {
		assertEquals(3, WatchlistStatus.values().length);
	}

	@Test
	void valueOfFindsStatus() {
		assertEquals(WatchlistStatus.WATCHED, WatchlistStatus.valueOf("WATCHED"));
	}

	@Test
	void valueOfUnknownIsRejected() {
		assertThrows(IllegalArgumentException.class, () -> WatchlistStatus.valueOf("DONE"));
	}
}
